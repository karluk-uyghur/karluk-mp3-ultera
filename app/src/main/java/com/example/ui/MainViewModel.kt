package com.example.ui

import android.Manifest
import android.content.IntentSender
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.BuildConfig
import com.example.R
import com.example.core.common.KarlukLocalLogger
import com.example.localization.LocaleHelper
import com.example.playback.external.ExternalMediaMetadataHelper
import com.example.data.database.ExcludedFolderEntity
import com.example.data.database.SafFolderEntity
import com.example.data.database.TrashItemEntity
import com.example.data.update.AppUpdateChecker
import com.example.domain.model.AccentOption
import com.example.domain.model.Album
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.Artist
import com.example.domain.model.AudioEffectsState
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.FolderItem
import com.example.domain.model.LyricsData
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.model.SortOption
import com.example.domain.model.StorageStats
import com.example.domain.model.TextColorOption
import com.example.domain.model.ThemeAtmosphere
import com.example.domain.model.UserSettings
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.musicRepository
    private val prefs = container.preferencesRepository
    private val player = container.playbackController
    private val effects = container.audioEffectsManager
    private val audioProcessor = container.audioProcessor
    private val logger = container.logger
    private val sovereignty = container.dataSovereigntyManager

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        logger.logEvent(KarlukLocalLogger.Level.ERROR, "viewmodel", "Unhandled coroutine error", throwable)
    }

    private fun launchSafe(
        context: CoroutineContext = EmptyCoroutineContext,
        block: suspend CoroutineScope.() -> Unit
    ): Job = viewModelScope.launch(context + coroutineExceptionHandler) {
        runCatching { block() }.onFailure { err ->
            logger.logEvent(KarlukLocalLogger.Level.WARN, "viewmodel", "Recovered async failure", err)
        }
    }

    val userSettings: StateFlow<UserSettings> = prefs.userSettingsFlow
        .catch { emit(prefs.getInitialSettingsSync()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, prefs.getInitialSettingsSync())

    val allSongs: StateFlow<List<Song>> = repo.allSongsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSongsCount: StateFlow<Int> = allSongs
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val filteredMusicSongs: StateFlow<List<Song>> = repo.filteredMusicSongsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<Song>> = repo.favoriteSongsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historySongs: StateFlow<List<Song>> = repo.historySongsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = allSongs
        .map { repo.computeAlbums(it) }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = allSongs
        .map { repo.computeArtists(it) }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderItem>> = allSongs
        .map { repo.computeFolders(it) }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repo.playlistsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safFolders: StateFlow<List<SafFolderEntity>> = repo.safFoldersFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val excludedFolders: StateFlow<List<ExcludedFolderEntity>> = repo.excludedFoldersFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashItems: StateFlow<List<TrashItemEntity>> = repo.trashItemsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<String>> = repo.searchHistoryFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageStats: StateFlow<StorageStats> = combine(allSongs, safFolders) { songs, saf ->
        repo.computeStorageStats(songs, saf.size)
    }
        .flowOn(Dispatchers.Default)
        .catch { emit(StorageStats()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageStats())

    val playbackState: StateFlow<PlaybackState> = player.playbackState
    val audioEffectsState: StateFlow<AudioEffectsState> = effects.state
    val spectrumFlow: StateFlow<FloatArray> = audioProcessor.spectrumFlow

    /**
     * Lightweight playback summary (active songId + isPlaying) that ignores 500ms positionMs ticks,
     * preventing full-screen recompositions on Library, Favorites, Search, History, and Collection screens.
     */
    val activeSongState: StateFlow<Pair<Long?, Boolean>> = playbackState
        .map { it.currentSong?.id to it.isPlaying }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            player.playbackState.value.let { it.currentSong?.id to it.isPlaying }
        )

    /**
     * Isolated 500ms position/duration pair directly from PlaybackController (zero PlaybackState copies or queue scans).
     */
    val playbackPositionFlow: StateFlow<Pair<Long, Long>> = player.playbackPositionFlow

    /**
     * Playback state with positionMs normalized to 0L so Home/NowPlaying screens only recompose
     * on real playback metadata/control changes (song, play/pause, shuffle, repeat, speed, error).
     */
    val stablePlaybackState: StateFlow<PlaybackState> = playbackState
        .map { it.copy(positionMs = 0L) }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            player.playbackState.value.copy(positionMs = 0L)
        )

    /**
     * Queue snapshot ignoring positionMs ticks so QueueScreen LazyColumn never recomposes every 500ms.
     */
    val queueState: StateFlow<Pair<List<Song>, Int>> = playbackState
        .map { it.queue to it.currentIndex }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            player.playbackState.value.let { it.queue to it.currentIndex }
        )

    /**
     * Lightweight sleep-timer summary for Settings so SettingsScreen does not recompose on 500ms playback ticks.
     */
    val sleepTimerState: StateFlow<Pair<Long, Boolean>> = playbackState
        .map { it.sleepTimerRemainingMs to it.sleepAfterCurrentTrack }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            player.playbackState.value.let { it.sleepTimerRemainingMs to it.sleepAfterCurrentTrack }
        )

    val currentLyrics: StateFlow<LyricsData?> = playbackState
        .map { it.currentSong?.id }
        .distinctUntilChanged()
        .flatMapLatest { songId ->
            if (songId == null) flowOf(null) else repo.observeLyrics(songId)
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _updateCheckFailed = MutableStateFlow(false)
    val updateCheckFailed: StateFlow<Boolean> = _updateCheckFailed.asStateFlow()

    private val _pendingDeleteRequest = MutableStateFlow<Pair<IntentSender, List<TrashItemEntity>>?>(null)
    val pendingDeleteRequest: StateFlow<Pair<IntentSender, List<TrashItemEntity>>?> = _pendingDeleteRequest.asStateFlow()

    private val _isDataTransferring = MutableStateFlow(false)
    val isDataTransferring: StateFlow<Boolean> = _isDataTransferring.asStateFlow()

    private val _vaultEncryptedReady = MutableStateFlow(false)
    val vaultEncryptedReady: StateFlow<Boolean> = _vaultEncryptedReady.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var initialSetupDone = false
    private var lastForegroundScanMs = 0L
    private var lastHydratedTrackCount = -1
    private var mediaObserverDebounceJob: Job? = null
    private var artworkHydrationJob: Job? = null
    @Volatile
    private var pendingScanAfterCurrent = false
    @Volatile
    private var pendingScanSilent = true

    fun setVisualizerActive(active: Boolean) {
        audioProcessor.visualizerActive = active
    }

    private val mediaStoreObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            scheduleAutoScanFromObserver()
        }
    }

    init {
        player.onServiceConnectedWithEmptyQueue = {
            launchSafe {
                val settings = prefs.userSettingsFlow.first()
                restoreLastPlaybackIfNeeded(settings)
            }
        }
        runCatching { player.connect() }
        runCatching {
            container.appContext.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaStoreObserver
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                container.appContext.contentResolver.registerContentObserver(
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
                    true,
                    mediaStoreObserver
                )
            }
        }

        // Keep player queue metadata (like favorite heart state, custom title, custom cover) synced with Room
        launchSafe {
            allSongs.collect { songs ->
                if (songs.isNotEmpty()) {
                    player.updateSongsMetadata(songs)
                }
            }
        }

        // Refresh notification & widget localization/theme/background immediately when settings change
        launchSafe {
            userSettings
                .map { "${it.language.code}|${it.themeAtmosphere.id}|${it.accentOption.id}|${it.customBackgroundUri.orEmpty()}" }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    player.refreshExternalMetadata()
                }
        }

        // Apply saved Equalizer & DSP preferences immediately on launch
        launchSafe {
            val saved = prefs.equalizerPrefsFlow.first()
            effects.applySavedPrefs(saved)
        }

        // Restore last played Nasheed and run startup scan ONLY on first launch or when Auto-Scan is enabled
        launchSafe {
            if (initialSetupDone) return@launchSafe
            initialSetupDone = true
            val settings = prefs.userSettingsFlow.first()
            restoreLastPlaybackIfNeeded(settings)
            val initialScanDone = prefs.hasCompletedInitialScanSync()
            val canAccessMedia = settings.onboardingCompleted || hasAudioPermission()
            val shouldScanOnLaunch = canAccessMedia && (!initialScanDone || settings.autoScanOnStartup)
            if (shouldScanOnLaunch) {
                lastForegroundScanMs = System.currentTimeMillis()
                runScanInternal(silent = true)
                restoreLastPlaybackIfNeeded(settings)
            }
            // Keep encrypted-at-rest snapshot synchronized well after cold startup settles
            launchSafe(Dispatchers.IO) {
                _vaultEncryptedReady.value = container.cryptoVault.hasEncryptedSnapshot()
                delay(5_000L)
                if (sovereignty.syncEncryptedVaultSnapshot()) {
                    _vaultEncryptedReady.value = true
                }
            }
            logger.logEvent(KarlukLocalLogger.Level.INFO, "lifecycle", "App ready offline mode v${BuildConfig.VERSION_NAME}")
        }
    }

    private fun hasAudioPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return runCatching {
            ContextCompat.checkSelfPermission(container.appContext, perm) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    private fun scheduleAutoScanFromObserver() {
        val settings = userSettings.value
        val autoScanAllowed = prefs.getAutoScanOnStartupSync() && settings.autoScanOnStartup
        if (!autoScanAllowed || (!settings.onboardingCompleted && !hasAudioPermission())) return
        mediaObserverDebounceJob?.cancel()
        mediaObserverDebounceJob = launchSafe {
            delay(3_500L)
            if (!prefs.getAutoScanOnStartupSync() || !userSettings.value.autoScanOnStartup) return@launchSafe
            lastForegroundScanMs = System.currentTimeMillis()
            runScanInternal(silent = true)
        }
    }

    fun onAppForegrounded() {
        runCatching { player.connect() }
        val settings = userSettings.value
        val autoScanAllowed = prefs.getAutoScanOnStartupSync() && settings.autoScanOnStartup
        if (!autoScanAllowed || (!settings.onboardingCompleted && !hasAudioPermission())) return
        val now = System.currentTimeMillis()
        // Never re-scan aggressively on every resume; wait at least 60s between background foreground checks
        if (now - lastForegroundScanMs < 60_000L) return
        lastForegroundScanMs = now
        launchSafe {
            runScanInternal(silent = true)
        }
    }

    private fun isTrackFileReachable(song: Song): Boolean {
        if (!song.uri.startsWith("file://")) return true
        val path = runCatching { Uri.parse(song.uri).path }.getOrNull() ?: return false
        return runCatching {
            val f = File(path)
            f.exists() && f.length() > 0L
        }.getOrDefault(false)
    }

    private suspend fun restoreLastPlaybackIfNeeded(settings: UserSettings) {
        runCatching {
            if (!settings.resumePlaybackOnLaunch) return
            if (player.hasActiveQueueInService() || player.isConnecting()) return
            val targetSongId = settings.lastSongId.takeIf { it != -1L }
                ?: prefs.getLastSongIdSync().takeIf { it != -1L }
                ?: return
            val targetPos = if (settings.lastPositionMs > 0L) settings.lastPositionMs else prefs.getLastPositionMsSync()

            val librarySongs = repo.allSongsFlow.first().filter(::isTrackFileReachable)
            val libraryMap = librarySongs.associateBy { it.id }
            val savedQueueIds = prefs.getLastQueueIdsSync()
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
                    val singleSong = repo.getSongById(targetSongId)?.takeIf(::isTrackFileReachable)
                    if (singleSong != null) {
                        targetQueue = listOf(singleSong)
                        targetIdx = 0
                    } else if (savedQueue.isNotEmpty()) {
                        targetQueue = savedQueue
                        targetIdx = 0
                    } else {
                        return
                    }
                }
            }

            if (targetIdx >= 0) {
                player.playSongs(
                    songs = targetQueue,
                    startIndex = targetIdx,
                    autoPlay = false,
                    startPositionMs = if (targetQueue[targetIdx].id == targetSongId) targetPos else 0L
                )
            }
        }
    }

    fun rescanMedia() {
        lastForegroundScanMs = System.currentTimeMillis()
        launchSafe {
            runScanInternal(silent = false)
        }
    }

    fun onAudioPermissionGranted() {
        if (prefs.hasCompletedInitialScanSync() && !prefs.getAutoScanOnStartupSync()) return
        lastForegroundScanMs = System.currentTimeMillis()
        launchSafe {
            runScanInternal(silent = false)
        }
    }

    fun onAudioPermissionResumed(transitionedToGranted: Boolean) {
        val now = System.currentTimeMillis()
        val firstScanNeeded = !prefs.hasCompletedInitialScanSync()
        val autoScanAllowed = prefs.getAutoScanOnStartupSync() && userSettings.value.autoScanOnStartup
        if (transitionedToGranted) {
            if (!firstScanNeeded && !autoScanAllowed) return
            if (_isScanning.value || now - lastForegroundScanMs < 1500L) return
            lastForegroundScanMs = now
            launchSafe { runScanInternal(silent = false) }
        } else if (allSongs.value.isEmpty() && (firstScanNeeded || autoScanAllowed) && now - lastForegroundScanMs >= 3000L) {
            lastForegroundScanMs = now
            launchSafe { runScanInternal(silent = true) }
        }
    }

    private fun scheduleArtworkHydration(trackCount: Int) {
        if (trackCount <= 0 || trackCount == lastHydratedTrackCount) return
        lastHydratedTrackCount = trackCount
        artworkHydrationJob?.cancel()
        artworkHydrationJob = launchSafe(Dispatchers.IO) {
            delay(1_200L)
            repo.hydrateMissingArtworkInBackground()
        }
    }

    private suspend fun runScanInternal(silent: Boolean) {
        if (_isScanning.value) {
            pendingScanAfterCurrent = true
            if (!silent) pendingScanSilent = false
            return
        }
        _isScanning.value = true
        var currentSilent = silent
        var finalCount = 0
        try {
            while (true) {
                pendingScanAfterCurrent = false
                val count = repo.rescanAllMedia()
                finalCount = count
                if (hasAudioPermission() || count > 0) {
                    prefs.setInitialScanCompleted(true)
                }
                if (!currentSilent) {
                    val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                    _events.tryEmit(localizedCtx.getString(R.string.home_tracks_count, count))
                }
                if (!pendingScanAfterCurrent) break
                currentSilent = pendingScanSilent
                pendingScanSilent = true
            }
            scheduleArtworkHydration(finalCount)
        } catch (_: Throwable) {
        } finally {
            _isScanning.value = false
            pendingScanAfterCurrent = false
            pendingScanSilent = true
        }
    }

    fun addSafFolder(treeUri: Uri) {
        launchSafe {
            _isScanning.value = true
            try {
                val added = repo.addSafFolder(treeUri)
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                _events.tryEmit("+" + localizedCtx.getString(R.string.home_tracks_count, added))
            } catch (_: Throwable) {
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun removeSafFolder(treeUri: String) {
        launchSafe {
            runCatching {
                val removedIds = withContext(Dispatchers.IO) { repo.removeSafFolder(treeUri) }
                if (removedIds.isNotEmpty()) {
                    player.removeSongsFromQueueByIds(removedIds.toSet())
                }
            }
        }
    }

    fun removeAllSafFolders() {
        val current = safFolders.value
        if (current.isEmpty()) return
        launchSafe {
            runCatching {
                val removedIds = withContext(Dispatchers.IO) {
                    current.flatMap { repo.removeSafFolder(it.treeUri) }.toSet()
                }
                if (removedIds.isNotEmpty()) {
                    player.removeSongsFromQueueByIds(removedIds)
                }
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>, playImmediately: Boolean = true) {
        if (uris.isEmpty()) return
        launchSafe {
            _isScanning.value = true
            try {
                val outcome = repo.importAudioFiles(uris)
                if (outcome.songs.isNotEmpty() && playImmediately) {
                    player.playSongs(outcome.songs, 0, autoPlay = true)
                }
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                when {
                    outcome.songs.isNotEmpty() && outcome.skippedMusicCount > 0 -> {
                        _events.tryEmit(
                            "+${outcome.songs.size} • " +
                                localizedCtx.getString(R.string.music_filter_skipped_notice, outcome.skippedMusicCount)
                        )
                    }
                    outcome.songs.isNotEmpty() -> {
                        _events.tryEmit("+${outcome.songs.size}")
                    }
                    outcome.skippedMusicCount > 0 -> {
                        _events.tryEmit(
                            localizedCtx.getString(R.string.music_filter_skipped_notice, outcome.skippedMusicCount)
                        )
                    }
                }
            } catch (_: Throwable) {
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun playExternalUri(uri: Uri) {
        launchSafe {
            val song = runCatching { repo.importSingleExternalUri(uri) }.getOrNull()
            if (song == null) {
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                _events.tryEmit(localizedCtx.getString(R.string.music_filter_skipped_notice, 1))
                return@launchSafe
            }
            player.playSongs(listOf(song), 0, autoPlay = true)
        }
    }

    // Playback actions
    fun playSongs(songs: List<Song>, startIndex: Int = 0) = player.playSongs(songs, startIndex, autoPlay = true)
    fun shuffleAndPlay(songs: List<Song>) {
        if (songs.isEmpty()) return
        val shuffled = songs.shuffled()
        player.playSongs(shuffled, 0, autoPlay = true)
    }

    fun togglePlayPause() = player.togglePlayPause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun skipToNext() = player.skipToNext()
    fun skipToPrevious() = player.skipToPrevious()
    fun skipToQueueIndex(index: Int) = player.skipToQueueIndex(index)
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeatMode() = player.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = player.setPlaybackSpeed(speed)
    fun addToQueue(songs: List<Song>) = player.addToQueue(songs)
    fun playNext(song: Song) = player.playNext(song)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = player.moveQueueItem(fromIndex, toIndex)
    fun removeQueueItem(index: Int) = player.removeQueueItem(index)
    fun clearQueue() = player.clearQueue()
    fun retryPlayback() = player.retryPlayback()

    // Sleep timer
    fun setSleepTimerMinutes(minutes: Int) = player.setSleepTimerMinutes(minutes)
    fun setSleepAfterCurrentTrack() = player.setSleepAfterCurrentTrack()
    fun cancelSleepTimer() = player.cancelSleepTimer()

    // Favorites, Playlists, History, Lyrics, Search
    fun toggleFavorite(songId: Long) {
        launchSafe(Dispatchers.IO) {
            repo.toggleFavorite(songId)
            player.refreshSongFromRepository(songId)
        }
    }

    fun addSongsToFavorites(songIds: List<Long>) {
        launchSafe(Dispatchers.IO) {
            repo.setFavorites(songIds, true)
            val curId = player.playbackState.value.currentSong?.id
            if (curId != null && curId in songIds) {
                player.refreshSongFromRepository(curId)
            }
        }
    }

    fun createPlaylist(name: String, initialSongIds: List<Long> = emptyList()) {
        launchSafe(Dispatchers.IO) {
            repo.createPlaylist(name, initialSongIds)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        launchSafe(Dispatchers.IO) {
            repo.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        launchSafe(Dispatchers.IO) {
            repo.deletePlaylist(playlistId)
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        launchSafe(Dispatchers.IO) {
            repo.addSongsToPlaylist(playlistId, songIds)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        launchSafe(Dispatchers.IO) {
            repo.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun clearHistory() {
        launchSafe {
            runCatching {
                withContext(Dispatchers.IO) { repo.clearHistory() }
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                _events.tryEmit(localizedCtx.getString(R.string.history_removed_notice))
            }
        }
    }

    fun removeSongFromHistory(songId: Long) {
        launchSafe(Dispatchers.IO) {
            repo.removeSongFromHistory(songId)
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            _events.tryEmit(localizedCtx.getString(R.string.history_removed_notice))
        }
    }

    fun removeSongsFromHistory(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        launchSafe(Dispatchers.IO) {
            repo.removeSongsFromHistory(songIds)
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            _events.tryEmit(localizedCtx.getString(R.string.history_removed_notice))
        }
    }

    fun saveLyrics(songId: Long, rawContent: String) {
        launchSafe(Dispatchers.IO) {
            repo.saveLyrics(songId, rawContent)
        }
    }

    fun importLrcFile(songId: Long, lrcUri: Uri) {
        launchSafe(Dispatchers.IO) {
            repo.importLrcFileForSong(songId, lrcUri)
        }
    }

    fun saveSearchQuery(query: String) {
        launchSafe(Dispatchers.IO) {
            repo.saveSearchQuery(query)
        }
    }

    fun deleteSearchQuery(query: String) {
        launchSafe(Dispatchers.IO) {
            repo.deleteSearchQuery(query)
        }
    }

    fun clearSearchHistory() {
        launchSafe(Dispatchers.IO) {
            repo.clearSearchHistory()
        }
    }

    fun excludeFolder(folderPath: String, folderName: String) {
        launchSafe {
            runCatching {
                val removedIds = withContext(Dispatchers.IO) {
                    repo.excludeFolder(folderPath, folderName)
                }
                if (removedIds.isNotEmpty()) {
                    player.removeSongsFromQueueByIds(removedIds.toSet())
                }
            }
        }
    }

    fun restoreFolder(folderPath: String) {
        launchSafe(Dispatchers.IO) {
            runCatching { repo.restoreFolder(folderPath) }
        }
    }

    fun approveFilteredSongsAsNasheed(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        launchSafe {
            runCatching {
                withContext(Dispatchers.IO) {
                    repo.approveFilteredSongsAsNasheed(songIds)
                }
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                _events.tryEmit(localizedCtx.getString(R.string.filtered_music_moved_notice))
            }
        }
    }

    fun removeSongFromLibrary(songId: Long) {
        removeSongsFromLibrary(listOf(songId))
    }

    fun removeSongsFromLibrary(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        val distinctIds = songIds.distinct()
        launchSafe {
            runCatching {
                withContext(Dispatchers.IO) {
                    repo.removeSongsFromLibrary(distinctIds)
                }
                player.removeSongsFromQueueByIds(distinctIds.toSet())
            }
        }
    }

    fun moveRecentSong(songId: Long, delta: Int) {
        launchSafe(Dispatchers.IO) {
            runCatching { repo.moveRecentSong(songId, delta) }
        }
    }

    fun restoreTrashItem(item: TrashItemEntity) {
        launchSafe(Dispatchers.IO) {
            runCatching {
                repo.restoreTrashItem(item)
                val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
                _events.tryEmit(localizedCtx.getString(R.string.trash_restored_notice))
            }
        }
    }

    fun requestDeleteTrashItem(item: TrashItemEntity) {
        requestDeleteTrashItems(listOf(item))
    }

    fun requestEmptyTrash() {
        val currentItems = trashItems.value
        if (currentItems.isNotEmpty()) {
            requestDeleteTrashItems(currentItems)
        }
    }

    private fun requestDeleteTrashItems(items: List<TrashItemEntity>) {
        if (items.isEmpty() || _pendingDeleteRequest.value != null) return
        launchSafe {
            runCatching {
                val plan = withContext(Dispatchers.IO) { repo.preparePermanentDelete(items) }
                if (plan.intentSender != null) {
                    _pendingDeleteRequest.value = plan.intentSender to plan.itemsToFinalize
                }
            }.onFailure {
                runCatching {
                    withContext(Dispatchers.IO) { repo.finalizePermanentDelete(items) }
                }
            }
        }
    }

    fun onSystemDeleteResult(granted: Boolean) {
        val pending = _pendingDeleteRequest.value
        _pendingDeleteRequest.value = null
        if (granted && pending != null) {
            launchSafe {
                runCatching {
                    withContext(Dispatchers.IO) { repo.finalizePermanentDelete(pending.second) }
                }
            }
        }
    }

    fun renameSong(songId: Long, newTitle: String) {
        launchSafe(Dispatchers.IO) {
            repo.renameSong(songId, newTitle)
            player.refreshSongFromRepository(songId)
        }
    }

    fun setSongCustomBackground(songId: Long, uri: Uri) {
        launchSafe(Dispatchers.IO) {
            repo.saveSongBackgroundFromUri(songId, uri)
            ExternalMediaMetadataHelper.invalidateSongArtwork(songId)
            player.refreshSongFromRepository(songId)
        }
    }

    fun clearSongCustomBackground(songId: Long) {
        launchSafe(Dispatchers.IO) {
            repo.clearSongBackground(songId)
            ExternalMediaMetadataHelper.invalidateSongArtwork(songId)
            player.refreshSongFromRepository(songId)
        }
    }

    fun clearArtworkCache() {
        launchSafe(Dispatchers.IO) {
            repo.clearArtworkCache()
            ExternalMediaMetadataHelper.clearArtworkCache()
            player.refreshExternalMetadata()
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            logger.logEvent(KarlukLocalLogger.Level.INFO, "storage", "Artwork cache cleared")
            _events.tryEmit(localizedCtx.getString(R.string.storage_cache_cleared))
        }
    }

    fun exportDataAsJson(uri: Uri) {
        if (_isDataTransferring.value) return
        launchSafe {
            _isDataTransferring.value = true
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            try {
                val res = sovereignty.exportJsonToUri(uri)
                if (res.isSuccess) {
                    _vaultEncryptedReady.value = true
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "sovereignty", "JSON export completed")
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_export_success, "JSON"))
                } else {
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_invalid))
                }
            } finally {
                _isDataTransferring.value = false
            }
        }
    }

    fun exportDataAsMarkdown(uri: Uri) {
        if (_isDataTransferring.value) return
        launchSafe {
            _isDataTransferring.value = true
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            try {
                val res = sovereignty.exportMarkdownToUri(uri)
                if (res.isSuccess) {
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "sovereignty", "Markdown export completed")
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_export_success, "Markdown"))
                } else {
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_invalid))
                }
            } finally {
                _isDataTransferring.value = false
            }
        }
    }

    fun exportDataAsSqlite(uri: Uri) {
        if (_isDataTransferring.value) return
        launchSafe {
            _isDataTransferring.value = true
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            try {
                val res = sovereignty.exportSqliteToUri(uri)
                if (res.isSuccess) {
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "sovereignty", "SQLite export completed")
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_export_success, "SQLite"))
                } else {
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_invalid))
                }
            } finally {
                _isDataTransferring.value = false
            }
        }
    }

    fun importDataFromJson(uri: Uri) {
        if (_isDataTransferring.value) return
        launchSafe {
            _isDataTransferring.value = true
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            try {
                val res = sovereignty.importJsonFromUri(uri)
                if (res.isSuccess) {
                    _vaultEncryptedReady.value = true
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "sovereignty", "JSON import completed")
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_success, "JSON"))
                } else {
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_invalid))
                }
            } finally {
                _isDataTransferring.value = false
            }
        }
    }

    fun importDataFromSqlite(uri: Uri) {
        if (_isDataTransferring.value) return
        launchSafe {
            _isDataTransferring.value = true
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            try {
                val res = sovereignty.importSqliteFromUri(uri)
                if (res.isSuccess) {
                    _vaultEncryptedReady.value = true
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "sovereignty", "SQLite import completed")
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_success, "SQLite"))
                } else {
                    _events.tryEmit(localizedCtx.getString(R.string.sovereignty_import_invalid))
                }
            } finally {
                _isDataTransferring.value = false
            }
        }
    }

    fun cleanAllAppDataAndLogs() {
        launchSafe {
            val localizedCtx = LocaleHelper.wrapContext(container.appContext, userSettings.value.language)
            runCatching {
                withContext(Dispatchers.IO) {
                    repo.clearArtworkCache()
                    sovereignty.cleanUninstallWipe()
                    logger.clearLogs()
                }
                _vaultEncryptedReady.value = false
                logger.logEvent(KarlukLocalLogger.Level.INFO, "privacy", "Clean uninstall shred and wipe completed by user")
                _events.tryEmit(localizedCtx.getString(R.string.settings_clean_wipe_done))
            }.onFailure { err ->
                logger.logEvent(KarlukLocalLogger.Level.ERROR, "privacy", "Clean wipe failed", err)
                _events.tryEmit(KarlukLocalLogger.toFriendlyUyghurError(localizedCtx, err))
            }
        }
    }

    fun openUpdateDialogAndCheck() {
        // Zero background network on screen/dialog open; user manually taps channel or check button
        _updateCheckFailed.value = false
        _showUpdateDialog.value = true
        logger.logEvent(KarlukLocalLogger.Level.INFO, "updates", "Manual update channel opened")
    }

    fun checkForUpdates(manual: Boolean = true, openDialog: Boolean = manual) {
        if (!manual) {
            // Strictly prohibit unsolicited background network connections
            return
        }
        if (_isCheckingUpdate.value) return
        if (openDialog) {
            _showUpdateDialog.value = true
        }
        launchSafe {
            _isCheckingUpdate.value = true
            _updateCheckFailed.value = false
            try {
                val result = AppUpdateChecker.checkTelegramChannelForUpdate(BuildConfig.VERSION_NAME)
                val info = result.getOrNull()
                if (info != null) {
                    _updateInfo.value = info
                    if (info.isUpdateAvailable) {
                        _showUpdateDialog.value = true
                    }
                    logger.logEvent(KarlukLocalLogger.Level.INFO, "updates", "Manual check completed: v${info.latestVersion}")
                } else {
                    _updateCheckFailed.value = true
                    logger.logEvent(KarlukLocalLogger.Level.WARN, "updates", "Manual check unavailable offline")
                }
            } catch (t: Throwable) {
                _updateCheckFailed.value = true
                logger.logEvent(KarlukLocalLogger.Level.WARN, "updates", "Manual check failed cleanly", t)
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun dismissUpdateBanner() {
        _showUpdateDialog.value = false
    }

    // Equalizer & Audio Effects
    fun setEqualizerEnabled(enabled: Boolean) {
        effects.setEqualizerEnabled(enabled)
        persistEffects()
    }

    fun setEqualizerBand(bandIndex: Int, levelMb: Short) {
        effects.setBandLevel(bandIndex, levelMb)
        persistEffects()
    }

    fun applyEqualizerPreset(preset: EqualizerPreset) {
        effects.applyPreset(preset, autoEnable = true)
        persistEffects()
    }

    fun setBassBoost(enabled: Boolean, strength: Int) {
        effects.setBassBoost(enabled, strength)
        persistEffects()
    }

    fun setVirtualizer(enabled: Boolean, strength: Int) {
        effects.setVirtualizer(enabled, strength)
        persistEffects()
    }

    fun setLoudnessEnhancer(enabled: Boolean, gainMb: Int) {
        effects.setLoudnessEnhancer(enabled, gainMb)
        persistEffects()
    }

    fun setBalance(balance: Float) {
        audioProcessor.balance = balance
        effects.setBalance(balance)
        persistEffects()
    }

    private fun persistEffects() {
        launchSafe(Dispatchers.IO) {
            prefs.saveEqualizerPrefs(effects.toSavedPrefs())
        }
    }

    // Settings
    fun setOnboardingCompleted(completed: Boolean) {
        prefs.setOnboardingCompletedSync(completed)
        launchSafe { prefs.setOnboardingCompleted(completed) }
    }

    fun setLanguage(language: AppLanguage, onApplied: () -> Unit = {}) {
        prefs.setLanguageSync(language)
        launchSafe {
            prefs.setLanguage(language)
            onApplied()
        }
    }

    fun setThemeAtmosphere(atmosphere: ThemeAtmosphere) {
        launchSafe { prefs.setThemeAtmosphere(atmosphere) }
    }

    fun setAccentOption(accent: AccentOption) {
        launchSafe { prefs.setAccentOption(accent) }
    }

    fun setTextColorOption(option: TextColorOption) {
        launchSafe { prefs.setTextColorOption(option) }
    }

    fun setCustomTextColorArgb(argb: Long) {
        launchSafe { prefs.setCustomTextColorArgb(argb) }
    }

    fun setFontScale(scale: Float) {
        launchSafe { prefs.setFontScale(scale) }
    }

    fun setGlassOpacity(opacity: Float) {
        launchSafe { prefs.setGlassOpacity(opacity) }
    }

    fun setReducedMotion(reduced: Boolean) {
        launchSafe { prefs.setReducedMotion(reduced) }
    }

    fun setLowPowerMode(lowPower: Boolean) {
        launchSafe { prefs.setLowPowerMode(lowPower) }
    }

    fun setResumePlayback(resume: Boolean) {
        launchSafe { prefs.setResumePlayback(resume) }
    }

    fun setGaplessPlayback(gapless: Boolean) {
        launchSafe { prefs.setGaplessPlayback(gapless) }
    }

    fun setAutoScanOnStartup(autoScan: Boolean) {
        launchSafe { prefs.setAutoScanOnStartup(autoScan) }
    }

    fun setLibrarySortOption(option: SortOption) {
        prefs.setLibrarySortOptionSync(option)
        launchSafe { prefs.setLibrarySortOption(option) }
    }

    fun setCustomBackground(uri: Uri) {
        launchSafe { prefs.saveCustomBackgroundFromUri(uri) }
    }

    fun clearCustomBackground() {
        launchSafe { prefs.clearCustomBackground() }
    }

    override fun onCleared() {
        super.onCleared()
        mediaObserverDebounceJob?.cancel()
        runCatching {
            container.appContext.contentResolver.unregisterContentObserver(mediaStoreObserver)
        }
        player.onUiDetached()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
