package com.example.playback.controller

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.datastore.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.domain.model.PlaybackState
import com.example.domain.model.PlaybackStatus
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.playback.external.ExternalMediaMetadataHelper
import com.example.playback.service.KarlukPlaybackService
import com.example.widget.KarlukPlayerWidgetProvider
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class PlaybackController(
    private val context: Context,
    private val musicRepository: MusicRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val controllerExceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + controllerExceptionHandler)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var artworkEnrichmentJob: Job? = null
    private var lastRecordedSongId: Long = -1L
    @Volatile
    private var lastEnrichedSignature: String? = null
    private val restoreQueueMutex = Mutex()

    private val _playbackState = MutableStateFlow(
        PlaybackState(
            shuffleEnabled = preferencesRepository.getShuffleEnabledSync(),
            repeatMode = preferencesRepository.getRepeatModeSync(),
            playbackSpeed = preferencesRepository.getPlaybackSpeedSync()
        )
    )
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _playbackPositionFlow = MutableStateFlow(0L to 0L)
    val playbackPositionFlow: StateFlow<Pair<Long, Long>> = _playbackPositionFlow.asStateFlow()

    private val songMap = LinkedHashMap<Long, Song>()
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()

    @Volatile
    var onServiceConnectedWithEmptyQueue: (() -> Unit)? = null

    private var connectingStartedAtMs: Long = 0L

    fun isConnecting(): Boolean {
        val future = controllerFuture ?: return false
        if (future.isDone || future.isCancelled) return false
        return (android.os.SystemClock.elapsedRealtime() - connectingStartedAtMs) < 4_500L
    }

    fun hasActiveQueueInService(): Boolean =
        mediaController?.let { it.isConnected && it.mediaItemCount > 0 } == true

    private fun isEffectivelyPlaying(player: Player): Boolean {
        if (player.mediaItemCount <= 0) return false
        if (player.isPlaying) return true
        return player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
    }

    fun connect() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            scope.launch { connect() }
            return
        }
        val existing = mediaController
        if (existing != null) {
            if (existing.isConnected) {
                syncFromPlayer(existing)
                if (isEffectivelyPlaying(existing)) {
                    startProgressLoop()
                } else {
                    stopProgressLoop()
                }
                return
            } else {
                mediaController = null
            }
        }
        val activeFuture = controllerFuture
        if (activeFuture != null) {
            val elapsed = android.os.SystemClock.elapsedRealtime() - connectingStartedAtMs
            if (!activeFuture.isDone && !activeFuture.isCancelled && elapsed < 4_500L) {
                return
            }
            runCatching { MediaController.releaseFuture(activeFuture) }
            controllerFuture = null
        }
        runCatching {
            val token = SessionToken(context, ComponentName(context, KarlukPlaybackService::class.java))
            connectingStartedAtMs = android.os.SystemClock.elapsedRealtime()
            val future = MediaController.Builder(context, token)
                .setListener(object : MediaController.Listener {
                    override fun onDisconnected(controller: MediaController) {
                        if (mediaController === controller) {
                            mediaController = null
                        }
                        controllerFuture = null
                        connectingStartedAtMs = 0L
                        stopProgressLoop()
                        _playbackState.update { state ->
                            state.copy(
                                isPlaying = false,
                                status = if (state.currentSong != null) PlaybackStatus.PAUSED else PlaybackStatus.IDLE
                            )
                        }
                    }
                })
                .buildAsync()
            controllerFuture = future
            future.addListener({
                controllerFuture = null
                connectingStartedAtMs = 0L
                try {
                    val controller = future.get()
                    if (!controller.isConnected) {
                        return@addListener
                    }
                    mediaController = controller
                    if (controller.mediaItemCount == 0) {
                        controller.shuffleModeEnabled = _playbackState.value.shuffleEnabled
                        controller.repeatMode = _playbackState.value.repeatMode.toPlayerRepeatMode()
                        val savedSpeed = _playbackState.value.playbackSpeed
                        if (savedSpeed != 1.0f) {
                            controller.setPlaybackParameters(PlaybackParameters(savedSpeed))
                        }
                    }
                    attachListener(controller)
                    val queued = pendingActions.toList()
                    pendingActions.clear()
                    if (queued.isNotEmpty()) {
                        queued.forEach { action -> runCatching { action(controller) } }
                    } else if (controller.mediaItemCount == 0) {
                        onServiceConnectedWithEmptyQueue?.invoke()
                    } else {
                        syncFromPlayer(controller)
                    }
                    if (isEffectivelyPlaying(controller)) {
                        startProgressLoop()
                    } else {
                        stopProgressLoop()
                    }
                } catch (_: Throwable) {
                    mediaController = null
                    controllerFuture = null
                }
            }, MoreExecutors.directExecutor())
        }.onFailure {
            controllerFuture = null
            connectingStartedAtMs = 0L
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            scope.launch { withController(block) }
            return
        }
        val current = mediaController
        if (current != null && current.isConnected) {
            runCatching { block(current) }
        } else {
            if (current != null && !current.isConnected) {
                mediaController = null
            }
            if (pendingActions.size >= 16) {
                pendingActions.removeAt(0)
            }
            pendingActions.add(block)
            connect()
        }
    }

    private fun ensureQueuePrepared(player: MediaController): Boolean {
        if (player.mediaItemCount > 0) return true
        val snapshot = _playbackState.value
        val queue = snapshot.queue
        if (queue.isEmpty()) return false
        return runCatching {
            queue.forEach { songMap[it.id] = it }
            val safeIdx = snapshot.currentIndex.coerceIn(0, queue.lastIndex)
            val pos = snapshot.positionMs.coerceAtLeast(0L)
            player.setMediaItems(queue.mapNotNull { it.toMediaItemOrNull() }, safeIdx, pos)
            player.prepare()
            true
        }.getOrDefault(false)
    }

    private fun attachListener(player: Player) {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && _playbackState.value.sleepAfterCurrentTrack) {
                    player.pause()
                    cancelSleepTimer()
                }
                syncFromPlayer(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val activePlaying = isPlaying || isEffectivelyPlaying(player)
                if (activePlaying) startProgressLoop() else stopProgressLoop()
                syncFromPlayer(player)
                if (!activePlaying) persistCurrentPosition(player, saveQueue = false)
                KarlukPlayerWidgetProvider.requestUpdate(context)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                val activePlaying = isEffectivelyPlaying(player)
                if (activePlaying) {
                    startProgressLoop()
                } else {
                    stopProgressLoop()
                    persistCurrentPosition(player, saveQueue = false)
                }
                syncFromPlayer(player)
                KarlukPlayerWidgetProvider.requestUpdate(context)
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                if (isEffectivelyPlaying(player)) startProgressLoop() else stopProgressLoop()
                syncFromPlayer(player)
                KarlukPlayerWidgetProvider.requestUpdate(context)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (_playbackState.value.sleepAfterCurrentTrack &&
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                ) {
                    player.pause()
                    cancelSleepTimer()
                }
                syncFromPlayer(player)
                scheduleCurrentArtworkEnrichment(force = false)
                KarlukPlayerWidgetProvider.requestUpdate(context)
                persistCurrentPosition(player, saveQueue = true)
                val songId = mediaItem?.mediaId?.toLongOrNull() ?: return
                if (songId != lastRecordedSongId) {
                    lastRecordedSongId = songId
                    scope.launch(Dispatchers.IO) {
                        runCatching { musicRepository.recordPlayHistory(songId) }
                    }
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncFromPlayer(player)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncFromPlayer(player)
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                syncFromPlayer(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                _playbackState.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Unsupported or inaccessible audio file"
                    )
                }
            }
        })
    }

    private fun syncFromPlayer(player: Player, pendingAutoPlay: Boolean? = null) {
        runCatching {
            val count = player.mediaItemCount.coerceAtLeast(0)
            val queue = (0 until count).mapNotNull { idx ->
                val id = player.getMediaItemAt(idx).mediaId.toLongOrNull()
                id?.let { songMap[it] }
            }
            val currentIdx = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
            val currentSong = player.currentMediaItem?.mediaId?.toLongOrNull()?.let { songMap[it] }
                ?: queue.getOrNull(currentIdx)

            val transitioningToPlay = count > 0 &&
                player.playbackState == Player.STATE_IDLE &&
                _playbackState.value.status != PlaybackStatus.ERROR &&
                (pendingAutoPlay == true || (pendingAutoPlay == null && player.playWhenReady && _playbackState.value.isPlaying))

            val activePlaying = when (pendingAutoPlay) {
                false -> false
                else -> transitioningToPlay || isEffectivelyPlaying(player)
            }

            val status = when (player.playbackState) {
                Player.STATE_IDLE -> when {
                    transitioningToPlay -> PlaybackStatus.BUFFERING
                    _playbackState.value.status == PlaybackStatus.ERROR -> PlaybackStatus.ERROR
                    else -> PlaybackStatus.IDLE
                }
                Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
                Player.STATE_READY -> if (activePlaying) PlaybackStatus.PLAYING else if (currentSong != null) PlaybackStatus.PAUSED else PlaybackStatus.READY
                Player.STATE_ENDED -> PlaybackStatus.ENDED
                else -> PlaybackStatus.IDLE
            }

            val repeatOption = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                else -> RepeatModeOption.OFF
            }

            val posMs = player.currentPosition.coerceAtLeast(0L)
            val durMs = player.duration.takeIf { d -> d > 0 } ?: (currentSong?.duration ?: 0L)
            _playbackPositionFlow.value = posMs to durMs

            _playbackState.update {
                it.copy(
                    currentSong = currentSong,
                    queue = queue,
                    currentIndex = currentIdx,
                    status = status,
                    isPlaying = activePlaying,
                    positionMs = posMs,
                    durationMs = durMs,
                    shuffleEnabled = player.shuffleModeEnabled,
                    repeatMode = repeatOption,
                    playbackSpeed = player.playbackParameters.speed,
                    errorMessage = if (status != PlaybackStatus.ERROR) null else it.errorMessage
                )
            }
            if (currentSong != null) {
                scheduleCurrentArtworkEnrichment(force = false)
            }
        }
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            var ticks = 0
            while (isActive) {
                val player = mediaController
                if (player == null || !player.isConnected) {
                    progressJob = null
                    break
                }
                if (player.isPlaying) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { d -> d > 0 } ?: _playbackPositionFlow.value.second.takeIf { it > 0L } ?: _playbackState.value.durationMs
                    val prev = _playbackPositionFlow.value
                    if (pos != prev.first || dur != prev.second) {
                        _playbackPositionFlow.value = pos to dur
                    }
                    ticks++
                    if (ticks % 16 == 0) {
                        // Lightweight async SharedPrefs mirror write only (zero DataStore/Flow churn while playing)
                        val activeSongId = runCatching { player.currentMediaItem?.mediaId?.toLongOrNull() }.getOrNull()
                        if (activeSongId != null) {
                            preferencesRepository.saveLastPlaybackSync(activeSongId, pos, commit = false)
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistCurrentPosition(player: Player, saveQueue: Boolean = false) {
        val songId = runCatching { player.currentMediaItem?.mediaId?.toLongOrNull() }.getOrNull() ?: return
        val pos = runCatching { player.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
        val queueIds = if (saveQueue) {
            runCatching {
                (0 until player.mediaItemCount).mapNotNull { idx ->
                    player.getMediaItemAt(idx).mediaId.toLongOrNull()
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        preferencesRepository.saveLastPlaybackSync(songId, pos, queueIds)
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.saveLastPlayback(songId, pos, queueIds) }
        }
    }

    private fun clearSavedPlayback() {
        lastRecordedSongId = -1L
        lastEnrichedSignature = null
        preferencesRepository.saveLastPlaybackSync(-1L, 0L, emptyList())
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.saveLastPlayback(-1L, 0L, emptyList()) }
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, autoPlay: Boolean = true, startPositionMs: Long = 0L) {
        if (songs.isEmpty()) return
        songs.forEach { songMap[it.id] = it }
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        val selected = songs[safeIndex]
        val clampedStart = startPositionMs.coerceAtLeast(0L)
        val queueIds = songs.map { it.id }

        // Reflect selection immediately in state so UI doesn't flash empty while MediaController binds
        _playbackPositionFlow.value = clampedStart to selected.duration
        _playbackState.update {
            it.copy(
                currentSong = selected,
                queue = songs,
                currentIndex = safeIndex,
                status = if (autoPlay) PlaybackStatus.BUFFERING else PlaybackStatus.PAUSED,
                isPlaying = autoPlay,
                positionMs = clampedStart,
                durationMs = selected.duration,
                errorMessage = null
            )
        }
        lastEnrichedSignature = null
        preferencesRepository.saveLastPlaybackSync(selected.id, clampedStart, queueIds)
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.saveLastPlayback(selected.id, clampedStart, queueIds) }
        }
        KarlukPlayerWidgetProvider.requestUpdate(context)

        val mediaItems = songs.mapNotNull { it.toMediaItemOrNull() }
        if (mediaItems.isEmpty()) return
        val boundedIndex = safeIndex.coerceIn(0, mediaItems.lastIndex)
        withController { player ->
            player.playWhenReady = autoPlay
            player.setMediaItems(mediaItems, boundedIndex, clampedStart)
            player.prepare()
            _playbackState.update { it.copy(errorMessage = null) }
            syncFromPlayer(player, pendingAutoPlay = autoPlay)
            if (autoPlay) startProgressLoop() else stopProgressLoop()
            scheduleCurrentArtworkEnrichment(force = true)
            KarlukPlayerWidgetProvider.requestUpdate(context)
            if (autoPlay) {
                lastRecordedSongId = selected.id
                scope.launch(Dispatchers.IO) {
                    runCatching { musicRepository.recordPlayHistory(selected.id) }
                }
            }
        }
    }

    fun updateSongsMetadata(songs: List<Song>, forcePushToSession: Boolean = false) {
        if (songs.isEmpty()) return
        val changedById = LinkedHashMap<Long, Song>(songs.size)
        songs.forEach { updated ->
            val prev = songMap[updated.id]
            songMap[updated.id] = updated
            if (forcePushToSession || prev == null || prev != updated) {
                changedById[updated.id] = updated
            }
        }
        val controller = mediaController
        val cur = _playbackState.value
        val prevCurrent = cur.currentSong
        val updatedCurrent = prevCurrent?.let { songMap[it.id] ?: it }
        val updatedQueue = cur.queue.map { songMap[it.id] ?: it }

        val currentSongChanged = updatedCurrent != prevCurrent
        if (currentSongChanged || updatedQueue != cur.queue) {
            _playbackState.update { state ->
                state.copy(currentSong = updatedCurrent, queue = updatedQueue)
            }
        }

        if (controller != null && controller.isConnected && controller.mediaItemCount > 0) {
            if (cur.currentSong == null || cur.queue.size != controller.mediaItemCount) {
                syncFromPlayer(controller)
                if (isEffectivelyPlaying(controller)) startProgressLoop()
            } else if (changedById.isNotEmpty()) {
                val activeIdx = controller.currentMediaItemIndex
                val lang = preferencesRepository.getSavedLanguageSync()
                for (idx in 0 until controller.mediaItemCount) {
                    if (idx == activeIdx) continue
                    val item = controller.getMediaItemAt(idx)
                    val songId = item.mediaId.toLongOrNull() ?: continue
                    val updated = changedById[songId] ?: continue
                    val replacement = ExternalMediaMetadataHelper.buildMediaItem(
                        context = context,
                        song = updated,
                        language = lang,
                        artworkBytes = null
                    ) ?: continue
                    if (item.localConfiguration == replacement.localConfiguration &&
                        item.mediaMetadata != replacement.mediaMetadata
                    ) {
                        runCatching { controller.replaceMediaItem(idx, replacement) }
                    }
                }
            }
        }

        val activeId = updatedCurrent?.id
        if (forcePushToSession || (activeId != null && (currentSongChanged || activeId in changedById))) {
            scheduleCurrentArtworkEnrichment(force = true)
            KarlukPlayerWidgetProvider.requestUpdate(context)
        }
    }

    fun refreshExternalMetadata(invalidateArtworkForSongId: Long? = null) {
        if (invalidateArtworkForSongId != null) {
            ExternalMediaMetadataHelper.invalidateSongArtwork(invalidateArtworkForSongId)
        }
        KarlukPlayerWidgetProvider.invalidateArtworkCaches()
        lastEnrichedSignature = null
        val curQueue = _playbackState.value.queue
        if (curQueue.isNotEmpty()) {
            updateSongsMetadata(curQueue, forcePushToSession = true)
        } else {
            scheduleCurrentArtworkEnrichment(force = true)
            KarlukPlayerWidgetProvider.requestUpdate(context, forceFull = true)
        }
    }

    suspend fun refreshSongFromRepository(songId: Long) {
        val updated = withContext(Dispatchers.IO) {
            runCatching { musicRepository.getSongById(songId) }.getOrNull()
        } ?: return
        withContext(Dispatchers.Main.immediate) {
            updateSongsMetadata(listOf(updated), forcePushToSession = true)
        }
    }

    suspend fun restoreSavedQueueIfEmpty(): Boolean {
        if (hasActiveQueueInService() || _playbackState.value.queue.isNotEmpty()) return true
        return restoreQueueMutex.withLock {
            if (hasActiveQueueInService() || _playbackState.value.queue.isNotEmpty()) return@withLock true
            val targetSongId = preferencesRepository.getLastSongIdSync().takeIf { it > 0L } ?: return@withLock false
            val targetPos = preferencesRepository.getLastPositionMsSync()
            val savedQueueIds = preferencesRepository.getLastQueueIdsSync()

            val librarySongs = withContext(Dispatchers.IO) {
                runCatching {
                    musicRepository.allSongsFlow.first().filter(::isReachableAudioSong)
                }.getOrDefault(emptyList())
            }
            val libraryMap = librarySongs.associateBy { it.id }
            val savedQueue = savedQueueIds.mapNotNull { libraryMap[it] }

            val targetQueue: List<Song>
            val targetIdx: Int
            when {
                savedQueue.any { it.id == targetSongId } -> {
                    targetQueue = savedQueue
                    targetIdx = savedQueue.indexOfFirst { it.id == targetSongId }
                }
                librarySongs.any { it.id == targetSongId } -> {
                    targetQueue = librarySongs
                    targetIdx = librarySongs.indexOfFirst { it.id == targetSongId }
                }
                else -> {
                    val singleSong = withContext(Dispatchers.IO) {
                        runCatching { musicRepository.getSongById(targetSongId)?.takeIf(::isReachableAudioSong) }.getOrNull()
                    }
                    if (singleSong != null) {
                        targetQueue = listOf(singleSong)
                        targetIdx = 0
                    } else {
                        return@withLock false
                    }
                }
            }

            if (targetIdx >= 0) {
                withContext(Dispatchers.Main.immediate) {
                    playSongs(
                        songs = targetQueue,
                        startIndex = targetIdx,
                        autoPlay = false,
                        startPositionMs = if (targetQueue[targetIdx].id == targetSongId) targetPos else 0L
                    )
                }
                true
            } else {
                false
            }
        }
    }

    private fun isReachableAudioSong(song: Song): Boolean {
        if (!song.uri.startsWith("file://")) return true
        val path = runCatching { Uri.parse(song.uri).path }.getOrNull() ?: return false
        return runCatching {
            val f = File(path)
            f.exists() && f.length() > 0L
        }.getOrDefault(false)
    }

    private fun scheduleCurrentArtworkEnrichment(force: Boolean) {
        val currentSong = _playbackState.value.currentSong ?: return
        val settings = preferencesRepository.getInitialSettingsSync()
        val sig = ExternalMediaMetadataHelper.buildMetadataSignature(currentSong, settings.language) +
            "|${settings.themeAtmosphere.id}|${settings.accentOption.id}"
        if (!force && sig == lastEnrichedSignature) return

        artworkEnrichmentJob?.cancel()
        artworkEnrichmentJob = scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                ExternalMediaMetadataHelper.loadNotificationArtworkBytes(context, currentSong, settings)
            }
            val player = mediaController ?: return@launch
            if (!player.isConnected) return@launch
            val activeIdx = player.currentMediaItemIndex
            val activeItem = player.currentMediaItem ?: return@launch
            if (activeItem.mediaId != currentSong.id.toString()) return@launch

            val enrichedItem = ExternalMediaMetadataHelper.buildMediaItem(
                context = context,
                song = currentSong,
                language = settings.language,
                artworkBytes = bytes
            ) ?: return@launch

            if (activeIdx in 0 until player.mediaItemCount &&
                activeItem.localConfiguration == enrichedItem.localConfiguration
            ) {
                runCatching {
                    player.replaceMediaItem(activeIdx, enrichedItem)
                    lastEnrichedSignature = sig
                }
            }
        }
    }

    fun togglePlayPause() {
        val current = mediaController
        if (current != null && current.isConnected) {
            withController { player ->
                if (!ensureQueuePrepared(player)) return@withController
                val shouldPause = isEffectivelyPlaying(player) ||
                    (_playbackState.value.isPlaying && player.playWhenReady && player.playbackState != Player.STATE_ENDED)
                if (shouldPause) {
                    player.pause()
                    stopProgressLoop()
                    syncFromPlayer(player, pendingAutoPlay = false)
                } else {
                    if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                        player.prepare()
                    }
                    if (player.playbackState == Player.STATE_ENDED) {
                        player.seekTo(0, 0L)
                    }
                    _playbackState.update { it.copy(errorMessage = null) }
                    player.play()
                    startProgressLoop()
                    syncFromPlayer(player, pendingAutoPlay = true)
                }
                KarlukPlayerWidgetProvider.requestUpdate(context)
            }
            return
        }

        // Controller is still connecting: update UI immediately and queue exact target play intent
        val snapshot = _playbackState.value
        if (snapshot.currentSong == null && snapshot.queue.isEmpty()) {
            withController { player ->
                if (!ensureQueuePrepared(player)) return@withController
                if (isEffectivelyPlaying(player)) {
                    player.pause()
                    stopProgressLoop()
                    syncFromPlayer(player, pendingAutoPlay = false)
                } else {
                    if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) player.prepare()
                    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0, 0L)
                    player.play()
                    startProgressLoop()
                    syncFromPlayer(player, pendingAutoPlay = true)
                }
                KarlukPlayerWidgetProvider.requestUpdate(context)
            }
            return
        }

        val targetPlay = !snapshot.isPlaying
        _playbackState.update {
            it.copy(
                isPlaying = targetPlay,
                status = if (targetPlay) PlaybackStatus.BUFFERING else PlaybackStatus.PAUSED,
                errorMessage = if (targetPlay) null else it.errorMessage
            )
        }
        KarlukPlayerWidgetProvider.requestUpdate(context)
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            if (!targetPlay) {
                player.pause()
                stopProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = false)
            } else {
                if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                    player.prepare()
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0, 0L)
                }
                _playbackState.update { it.copy(errorMessage = null) }
                player.play()
                startProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = true)
            }
            KarlukPlayerWidgetProvider.requestUpdate(context)
        }
    }

    fun seekTo(positionMs: Long) {
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            val clamped = positionMs.coerceAtLeast(0L)
            player.seekTo(clamped)
            val dur = player.duration.takeIf { d -> d > 0 } ?: _playbackPositionFlow.value.second.takeIf { it > 0L } ?: _playbackState.value.durationMs
            _playbackPositionFlow.value = clamped to dur
            _playbackState.update { it.copy(positionMs = clamped) }
            val songId = player.currentMediaItem?.mediaId?.toLongOrNull()
                ?: _playbackState.value.currentSong?.id
            if (songId != null) {
                preferencesRepository.saveLastPlaybackSync(songId, clamped)
                scope.launch(Dispatchers.IO) {
                    preferencesRepository.saveLastPlayback(songId, clamped)
                }
            }
            KarlukPlayerWidgetProvider.requestUpdate(context)
        }
    }

    fun skipToNext() {
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.play()
                startProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = true)
            } else if (player.mediaItemCount > 0) {
                player.seekTo(0, 0L)
                player.play()
                startProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = true)
            }
        }
    }

    fun skipToPrevious() {
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            if (player.currentPosition > 3500L) {
                player.seekTo(0L)
            } else if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
                player.play()
                startProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = true)
            } else {
                player.seekTo(0L)
            }
        }
    }

    fun skipToQueueIndex(index: Int) {
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            if (index in 0 until player.mediaItemCount) {
                player.seekTo(index, 0L)
                player.play()
                startProgressLoop()
                syncFromPlayer(player, pendingAutoPlay = true)
            }
        }
    }

    fun toggleShuffle() {
        val next = !_playbackState.value.shuffleEnabled
        _playbackState.update { it.copy(shuffleEnabled = next) }
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.setShuffleEnabled(next) }
        }
        withController { player ->
            player.shuffleModeEnabled = next
        }
        KarlukPlayerWidgetProvider.requestUpdate(context)
    }

    fun cycleRepeatMode() {
        val nextOption = when (_playbackState.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        _playbackState.update { it.copy(repeatMode = nextOption) }
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.setRepeatMode(nextOption) }
        }
        withController { player ->
            player.repeatMode = nextOption.toPlayerRepeatMode()
        }
        KarlukPlayerWidgetProvider.requestUpdate(context)
    }

    private fun RepeatModeOption.toPlayerRepeatMode(): Int = when (this) {
        RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
        scope.launch(Dispatchers.IO) {
            runCatching { preferencesRepository.setPlaybackSpeed(clamped) }
        }
        withController { player ->
            player.setPlaybackParameters(PlaybackParameters(clamped))
        }
    }

    fun addToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        songs.forEach { songMap[it.id] = it }
        withController { player ->
            if (player.mediaItemCount == 0) {
                playSongs(songs, 0, autoPlay = true)
            } else {
                player.addMediaItems(songs.mapNotNull { it.toMediaItemOrNull() })
                syncFromPlayer(player)
            }
        }
    }

    fun playNext(song: Song) {
        songMap[song.id] = song
        withController { player ->
            if (player.mediaItemCount == 0) {
                playSongs(listOf(song), 0, autoPlay = true)
            } else {
                val item = song.toMediaItemOrNull() ?: return@withController
                val insertIdx = (player.currentMediaItemIndex + 1).coerceAtMost(player.mediaItemCount)
                player.addMediaItem(insertIdx, item)
                syncFromPlayer(player)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { player ->
            if (fromIndex in 0 until player.mediaItemCount && toIndex in 0 until player.mediaItemCount && fromIndex != toIndex) {
                player.moveMediaItem(fromIndex, toIndex)
                syncFromPlayer(player)
            }
        }
    }

    fun removeQueueItem(index: Int) {
        withController { player ->
            if (index in 0 until player.mediaItemCount) {
                player.removeMediaItem(index)
                if (player.mediaItemCount == 0) {
                    player.stop()
                    clearSavedPlayback()
                }
                syncFromPlayer(player)
            }
        }
    }

    fun removeSongFromQueueById(songId: Long) {
        removeSongsFromQueueByIds(setOf(songId))
    }

    fun removeSongsFromQueueByIds(songIds: Set<Long>) {
        if (songIds.isEmpty()) return
        songIds.forEach { songMap.remove(it) }
        // Immediately reflect removal in state on any thread so UI updates cleanly without flashing stale items
        _playbackState.update { state ->
            val filteredQueue = state.queue.filter { it.id !in songIds }
            val nextCurrent = if (state.currentSong?.id in songIds) {
                filteredQueue.firstOrNull()
            } else {
                state.currentSong
            }
            val nextIndex = nextCurrent?.let { cur -> filteredQueue.indexOfFirst { it.id == cur.id } } ?: -1
            if (filteredQueue.isEmpty()) {
                _playbackPositionFlow.value = 0L to 0L
                state.copy(
                    currentSong = null,
                    queue = emptyList(),
                    currentIndex = -1,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    status = PlaybackStatus.IDLE,
                    errorMessage = null
                )
            } else {
                state.copy(
                    currentSong = nextCurrent,
                    queue = filteredQueue,
                    currentIndex = nextIndex
                )
            }
        }

        withController { player ->
            for (i in (player.mediaItemCount - 1) downTo 0) {
                val id = player.getMediaItemAt(i).mediaId.toLongOrNull()
                if (id != null && id in songIds) {
                    player.removeMediaItem(i)
                }
            }
            if (player.mediaItemCount == 0) {
                player.clearMediaItems()
                player.stop()
                stopProgressLoop()
                clearSavedPlayback()
            } else {
                persistCurrentPosition(player)
            }
            syncFromPlayer(player)
        }
    }

    fun clearQueue() {
        withController { player ->
            player.clearMediaItems()
            player.stop()
            stopProgressLoop()
            clearSavedPlayback()
            syncFromPlayer(player)
            KarlukPlayerWidgetProvider.requestUpdate(context)
        }
    }

    fun retryPlayback() {
        withController { player ->
            if (!ensureQueuePrepared(player)) return@withController
            _playbackState.update { it.copy(errorMessage = null) }
            player.prepare()
            player.play()
            startProgressLoop()
            syncFromPlayer(player, pendingAutoPlay = true)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val totalMs = minutes * 60_000L
        _playbackState.update {
            it.copy(sleepTimerRemainingMs = totalMs, sleepAfterCurrentTrack = false)
        }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1_000L
                _playbackState.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L)) }
            }
            if (remaining <= 0L) {
                mediaController?.pause()
                _playbackState.update { it.copy(sleepTimerRemainingMs = 0L) }
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        _playbackState.update {
            it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _playbackState.update {
            it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false)
        }
    }

    fun syncPositionFromService(
        songId: Long?,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean? = null
    ) {
        val currentId = _playbackState.value.currentSong?.id
        val mappedSong = songId?.let { songMap[it] }
        val songChanged = songId != null && currentId != null && songId != currentId
        if (!songChanged || mappedSong != null) {
            val safePos = positionMs.coerceAtLeast(0L)
            val safeDur = durationMs.takeIf { it > 0L }
                ?: mappedSong?.duration?.takeIf { it > 0L }
                ?: if (!songChanged) {
                    _playbackPositionFlow.value.second.takeIf { it > 0L } ?: _playbackState.value.durationMs
                } else {
                    0L
                }
            val prev = _playbackPositionFlow.value
            if (safePos != prev.first || safeDur != prev.second) {
                _playbackPositionFlow.value = safePos to safeDur
            }
        }
        val controllerStartingPlay = mediaController?.let {
            it.isConnected && it.playWhenReady && it.playbackState == Player.STATE_IDLE && it.mediaItemCount > 0
        } == true
        val effectiveIncomingPlaying = if (isPlaying == false && controllerStartingPlay) {
            true
        } else {
            isPlaying
        }
        val needsSongUpdate = songChanged && mappedSong != null
        val needsPlayUpdate = effectiveIncomingPlaying != null && _playbackState.value.isPlaying != effectiveIncomingPlaying
        if (needsSongUpdate || needsPlayUpdate) {
            _playbackState.update { state ->
                val resolvedPlaying = effectiveIncomingPlaying ?: state.isPlaying
                val resolvedSong = if (needsSongUpdate) mappedSong else state.currentSong
                state.copy(
                    currentSong = resolvedSong,
                    isPlaying = resolvedPlaying,
                    status = when {
                        state.status == PlaybackStatus.BUFFERING && resolvedPlaying -> PlaybackStatus.BUFFERING
                        resolvedPlaying -> PlaybackStatus.PLAYING
                        resolvedSong != null -> PlaybackStatus.PAUSED
                        else -> PlaybackStatus.IDLE
                    }
                )
            }
        }
    }

    fun onUiDetached() {
        stopProgressLoop()
    }

    fun release() {
        stopProgressLoop()
        artworkEnrichmentJob?.cancel()
        sleepTimerJob?.cancel()
        pendingActions.clear()
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        controllerFuture = null
        mediaController = null
    }

    private fun Song.toMediaItemOrNull(): MediaItem? {
        val lang = preferencesRepository.getSavedLanguageSync()
        return ExternalMediaMetadataHelper.buildMediaItem(
            context = context,
            song = this,
            language = lang,
            artworkBytes = null
        )
    }
}
