package com.example.playback.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.KarlukMp3ProApp
import com.example.MainActivity
import com.example.R
import com.example.domain.model.RepeatModeOption
import com.example.localization.LocaleHelper
import com.example.widget.KarlukPlayerWidgetProvider
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class KarlukPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var widgetTickerJob: Job? = null
    private val serviceExceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler)

    override fun onCreate() {
        super.onCreate()
        val container = (application as? KarlukMp3ProApp)?.container ?: return

        val defaultNotificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_karluk_notification)
            }
        setMediaNotificationProvider(defaultNotificationProvider)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(container.audioProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = runCatching {
            ExoPlayer.Builder(this, renderersFactory)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .build()
        }.getOrNull() ?: return

        runCatching {
            player.shuffleModeEnabled = container.preferencesRepository.getShuffleEnabledSync()
            player.repeatMode = when (container.preferencesRepository.getRepeatModeSync()) {
                RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
                RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
                RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            }
            val savedSpeed = container.preferencesRepository.getPlaybackSpeedSync()
            if (savedSpeed != 1.0f) {
                player.setPlaybackParameters(androidx.media3.common.PlaybackParameters(savedSpeed))
            }
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                serviceScope.launch {
                    runCatching {
                        val savedEq = container.preferencesRepository.equalizerPrefsFlow.first()
                        container.audioEffectsManager.attachToSession(audioSessionId, savedEq)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncServiceSnapshot(player, container)
                val activePlaying = isEffectivelyPlaying(player)
                if (activePlaying) {
                    startWidgetTicker()
                } else {
                    stopWidgetTicker()
                }
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val activePlaying = isPlaying || isEffectivelyPlaying(player)
                if (!activePlaying) {
                    runCatching { container.audioProcessor.resetSpectrum() }
                    stopWidgetTicker()
                } else {
                    startWidgetTicker()
                }
                syncServiceSnapshot(player, container, explicitPlaying = activePlaying)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                val activePlaying = isEffectivelyPlaying(player)
                if (!activePlaying) {
                    runCatching { container.audioProcessor.resetSpectrum() }
                    stopWidgetTicker()
                } else {
                    startWidgetTicker()
                }
                syncServiceSnapshot(player, container, explicitPlaying = activePlaying)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                val activePlaying = isEffectivelyPlaying(player)
                if (activePlaying) startWidgetTicker() else stopWidgetTicker()
                syncServiceSnapshot(player, container, explicitPlaying = activePlaying)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                refreshSessionCustomLayout()
                syncServiceSnapshot(player, container)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                refreshSessionCustomLayout()
                syncServiceSnapshot(player, container)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshSessionCustomLayout()
                syncServiceSnapshot(player, container)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncServiceSnapshot(player, container)
                KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    syncServiceSnapshot(player, container)
                    KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService)
                }
            }
        })

        exoPlayer = player

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivity = runCatching {
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrNull()

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val availableCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(COMMAND_TOGGLE_FAVORITE)
                    .add(COMMAND_TOGGLE_SHUFFLE)
                    .add(COMMAND_CYCLE_REPEAT)
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(availableCommands)
                    .build()
            }

            override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
                refreshSessionCustomLayout()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    ACTION_TOGGLE_FAVORITE -> {
                        val songId = session.player.currentMediaItem?.mediaId?.toLongOrNull()
                        if (songId != null && songId > 0L) {
                            serviceScope.launch(Dispatchers.IO) {
                                runCatching {
                                    container.musicRepository.toggleFavorite(songId)
                                    container.playbackController.refreshSongFromRepository(songId)
                                    refreshSessionCustomLayout()
                                    KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
                                }
                            }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_TOGGLE_SHUFFLE -> {
                        val nextShuffle = !session.player.shuffleModeEnabled
                        session.player.shuffleModeEnabled = nextShuffle
                        serviceScope.launch(Dispatchers.IO) {
                            runCatching { container.preferencesRepository.setShuffleEnabled(nextShuffle) }
                        }
                        refreshSessionCustomLayout()
                        KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    ACTION_CYCLE_REPEAT -> {
                        val nextRepeat = when (session.player.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        session.player.repeatMode = nextRepeat
                        val nextOption = when (nextRepeat) {
                            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                            else -> RepeatModeOption.OFF
                        }
                        serviceScope.launch(Dispatchers.IO) {
                            runCatching { container.preferencesRepository.setRepeatMode(nextOption) }
                        }
                        refreshSessionCustomLayout()
                        KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        mediaSession = runCatching {
            MediaSession.Builder(this, player)
                .setCallback(callback)
                .apply {
                    if (sessionActivity != null) {
                        setSessionActivity(sessionActivity)
                    }
                }
                .build()
        }.getOrNull()

        // Automatically keep session custom action layout & widget synced
        serviceScope.launch {
            container.playbackController.playbackState
                .map {
                    "${it.currentSong?.id}|${it.currentSong?.isFavorite == true}|${it.repeatMode}|${it.currentSong?.customBackgroundUri.orEmpty()}|${it.currentSong?.artworkUri.orEmpty()}"
                }
                .distinctUntilChanged()
                .collect {
                    refreshSessionCustomLayout()
                }
        }
        serviceScope.launch {
            container.preferencesRepository.userSettingsFlow
                .map { "${it.language.code}|${it.themeAtmosphere.id}|${it.accentOption.id}|${it.customBackgroundUri.orEmpty()}" }
                .distinctUntilChanged()
                .collect {
                    refreshSessionCustomLayout()
                    KarlukPlayerWidgetProvider.requestUpdate(this@KarlukPlaybackService, forceFull = true)
                }
        }
    }

    private fun refreshSessionCustomLayout() {
        val session = mediaSession ?: return
        val player = exoPlayer ?: return
        val container = (application as? KarlukMp3ProApp)?.container ?: return
        val lang = container.preferencesRepository.getSavedLanguageSync()
        val localizedCtx = LocaleHelper.wrapContext(this, lang)
        val currentSong = container.playbackController.playbackState.value.currentSong
        val isFav = currentSong?.isFavorite
            ?: player.currentMediaItem?.mediaMetadata?.extras?.getBoolean("is_favorite", false)
            ?: false

        val favButton = CommandButton.Builder(
            if (isFav) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        )
            .setCustomIconResId(if (isFav) R.drawable.ic_karluk_fav_filled else R.drawable.ic_karluk_fav_outline)
            .setDisplayName(
                localizedCtx.getString(
                    if (isFav) R.string.notif_favorite_remove else R.string.notif_favorite_add
                )
            )
            .setSessionCommand(COMMAND_TOGGLE_FAVORITE)
            .build()

        val repeatIconConst = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
            Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
            else -> CommandButton.ICON_REPEAT_OFF
        }
        val repeatResId = if (player.repeatMode == Player.REPEAT_MODE_ONE) {
            R.drawable.ic_karluk_repeat_one
        } else {
            R.drawable.ic_karluk_repeat
        }
        val repeatButton = CommandButton.Builder(repeatIconConst)
            .setCustomIconResId(repeatResId)
            .setDisplayName(localizedCtx.getString(R.string.notif_repeat))
            .setSessionCommand(COMMAND_CYCLE_REPEAT)
            .build()

        runCatching {
            session.setCustomLayout(listOf(favButton, repeatButton))
        }
    }

    private fun isEffectivelyPlaying(player: Player): Boolean {
        if (player.mediaItemCount <= 0) return false
        if (player.isPlaying) return true
        return player.playWhenReady &&
            player.playbackState != Player.STATE_ENDED &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
    }

    private fun syncServiceSnapshot(
        player: ExoPlayer,
        container: com.example.AppContainer,
        explicitPlaying: Boolean? = null
    ) {
        val songId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val posMs = player.currentPosition.coerceAtLeast(0L)
        val durMs = player.duration.takeIf { it > 0L } ?: 0L
        val activePlaying = explicitPlaying ?: isEffectivelyPlaying(player)
        val repeatModeOption = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        liveSnapshot = LivePlaybackSnapshot(
            songId = songId,
            isPlaying = activePlaying,
            positionMs = posMs,
            durationMs = durMs,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeatModeOption
        )
        container.playbackController.syncPositionFromService(
            songId = songId,
            positionMs = posMs,
            durationMs = durMs,
            isPlaying = activePlaying
        )
    }

    private fun startWidgetTicker() {
        val container = (application as? KarlukMp3ProApp)?.container

        if (widgetTickerJob?.isActive != true) {
            widgetTickerJob = serviceScope.launch {
                var checkCounter = 0
                var cachedHasWidget = KarlukPlayerWidgetProvider.hasPlacedWidgets(this@KarlukPlaybackService)
                while (isActive) {
                    val pm = runCatching { getSystemService(PowerManager::class.java) }.getOrNull()
                    val isInteractive = pm?.isInteractive != false
                    val isPowerSave = pm?.isPowerSaveMode == true ||
                        (container?.preferencesRepository?.getInitialSettingsSync()?.lowPowerMode == true)
                    delay(if (!isInteractive) 1_500L else if (isPowerSave) 1_000L else 500L)

                    val player = exoPlayer
                    if (player == null || !isEffectivelyPlaying(player)) {
                        widgetTickerJob = null
                        break
                    }
                    if (checkCounter % 8 == 0) {
                        cachedHasWidget = KarlukPlayerWidgetProvider.hasPlacedWidgets(this@KarlukPlaybackService)
                    }
                    checkCounter++

                    if (container != null) {
                        syncServiceSnapshot(player, container)
                    }
                    if (isInteractive && cachedHasWidget) {
                        KarlukPlayerWidgetProvider.requestAnimationFrame(this@KarlukPlaybackService)
                    }
                }
            }
        }
    }

    private fun stopWidgetTicker() {
        widgetTickerJob?.cancel()
        widgetTickerJob = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null && player.mediaItemCount > 0) {
            runCatching {
                val songId = player.currentMediaItem?.mediaId?.toLongOrNull()
                if (songId != null) {
                    val queueIds = (0 until player.mediaItemCount).mapNotNull { idx ->
                        player.getMediaItemAt(idx).mediaId.toLongOrNull()
                    }
                    val container = (application as? KarlukMp3ProApp)?.container
                    container?.preferencesRepository?.saveLastPlaybackSync(
                        songId = songId,
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        queueIds = queueIds,
                        commit = true
                    )
                }
            }
        }
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            runCatching { stopSelf() }
        }
    }

    override fun onDestroy() {
        stopWidgetTicker()
        liveSnapshot = null
        runCatching {
            val container = (application as? KarlukMp3ProApp)?.container
            container?.audioProcessor?.resetSpectrum()
            container?.audioEffectsManager?.release()
        }
        runCatching {
            mediaSession?.run {
                runCatching { player.release() }
                runCatching { release() }
                mediaSession = null
            }
        }
        exoPlayer = null
        runCatching { serviceScope.cancel() }
        super.onDestroy()
    }

    data class LivePlaybackSnapshot(
        val songId: Long?,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val shuffleEnabled: Boolean,
        val repeatMode: RepeatModeOption
    )

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val ACTION_TOGGLE_FAVORITE = "com.example.karluk.ACTION_TOGGLE_FAVORITE"
        const val ACTION_TOGGLE_SHUFFLE = "com.example.karluk.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.example.karluk.ACTION_CYCLE_REPEAT"

        @Volatile
        var liveSnapshot: LivePlaybackSnapshot? = null

        private val COMMAND_TOGGLE_FAVORITE = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
        private val COMMAND_TOGGLE_SHUFFLE = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)
        private val COMMAND_CYCLE_REPEAT = SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY)
    }
}
