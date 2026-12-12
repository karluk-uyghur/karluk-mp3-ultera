package com.example.playback.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.LruCache
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.example.KarlukMp3ProApp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.ThemeAtmosphere
import com.example.domain.model.UserSettings
import com.example.localization.LocaleHelper
import com.example.playback.external.ExternalMediaMetadataHelper
import com.example.widget.KarlukExternalArtworkRenderer
import com.google.common.collect.ImmutableList

/**
 * Custom Media3 Notification Provider that renders Karluk MP3 Pro's signature
 * glassmorphic player card directly in the system notification shade & lock screen,
 * featuring:
 * - Nasheed's own cover / user-picked custom background (or active app theme fallback)
 * - 16-band audio spectrum analyzer (ئاۋاز چاستوتىسى)
 * - Eurasian Sparrow (قۇشقاچ) flying/perched above the spectrum
 * - Bay Stallion & Warrior Horseman (چەۋەنداز) riding along the playback track
 * - Rounded Nasheed cover, localized metadata, and forced-LTR media controls.
 */
@OptIn(UnstableApi::class)
class KarlukMediaNotificationProvider(
    private val context: Context
) : MediaNotification.Provider {

    private val artworkCache = object : LruCache<String, Bitmap>(4) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }
    private val cardBgCache = object : LruCache<String, Bitmap>(6) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.app_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun getOrRenderArtwork(
        songId: Long,
        artworkUri: String?,
        accentArgb: Int,
        isDark: Boolean
    ): Bitmap? {
        val key = "$songId|${artworkUri ?: "karluk_default"}|$accentArgb|$isDark"
        artworkCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val rendered = runCatching {
            KarlukExternalArtworkRenderer.renderRoundedArtworkBitmap(
                context = context,
                artworkUri = artworkUri,
                sizePx = 96,
                accentArgb = accentArgb,
                isDark = isDark
            )
        }.getOrNull() ?: return null
        artworkCache.put(key, rendered)
        return rendered
    }

    private fun getOrRenderCardBackground(
        songId: Long,
        bgUri: String?,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
        accentArgb: Int
    ): Bitmap? {
        if (bgUri.isNullOrBlank()) return null
        val key = "$songId|$bgUri|${widthPx}x${heightPx}|$accentArgb"
        cardBgCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val rendered = runCatching {
            KarlukExternalArtworkRenderer.renderRoundedCardBackgroundBitmap(
                context = context,
                artworkUri = bgUri,
                widthPx = widthPx,
                heightPx = heightPx,
                cornerRadiusPx = cornerRadiusPx,
                accentArgb = accentArgb
            )
        }.getOrNull() ?: return null
        cardBgCache.put(key, rendered)
        return rendered
    }

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        ensureNotificationChannel()

        val player = mediaSession.player
        val appCtx = context.applicationContext
        val container = (appCtx as? KarlukMp3ProApp)?.container
        val settings = container?.preferencesRepository?.getInitialSettingsSync() ?: UserSettings()
        val localizedCtx = LocaleHelper.wrapContext(context, settings.language)

        val currentSong = container?.playbackController?.playbackState?.value?.currentSong
        val mediaMetadata = player.mediaMetadata

        val title = currentSong?.title?.takeIf { it.isNotBlank() }
            ?: mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: localizedCtx.getString(R.string.app_name)

        val rawArtist = currentSong?.artist ?: mediaMetadata.artist?.toString().orEmpty()
        val rawAlbum = currentSong?.album ?: mediaMetadata.albumTitle?.toString().orEmpty()
        val artist = ExternalMediaMetadataHelper.localizeArtist(context, rawArtist, settings.language)
        val album = ExternalMediaMetadataHelper.localizeAlbum(context, rawAlbum, settings.language)
        val subtitle = "$artist • $album"
        val formatLabel = currentSong?.formatLabel?.takeIf { it.isNotBlank() }
            ?: mediaMetadata.extras?.getString(ExternalMediaMetadataHelper.EXTRA_FORMAT_LABEL)?.takeIf { it.isNotBlank() }
            ?: "MP3"

        val isPlaying = player.mediaItemCount > 0 && (
            player.isPlaying || (
                player.playWhenReady &&
                    player.playbackState != Player.STATE_ENDED &&
                    player.playbackState != Player.STATE_IDLE &&
                    player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
                )
            )
        val posMs = player.currentPosition.coerceAtLeast(0L)
        val durMs = player.duration.takeIf { it > 0L }
            ?: currentSong?.duration?.takeIf { it > 0L }
            ?: 0L
        val progressFraction = if (durMs > 0L) {
            (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val isFavorite = currentSong?.isFavorite
            ?: mediaMetadata.extras?.getBoolean(ExternalMediaMetadataHelper.EXTRA_IS_FAVORITE, false)
            ?: false
        val shuffleEnabled = player.shuffleModeEnabled
        val repeatModeOption = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            else -> RepeatModeOption.OFF
        }

        val isDark = settings.themeAtmosphere != ThemeAtmosphere.SILVER_FROST
        val accentArgb = ExternalMediaMetadataHelper.resolveAccentArgb(settings.accentOption, isDark)
        val effectiveArtUri = currentSong?.let { ExternalMediaMetadataHelper.resolveEffectiveArtworkUri(it) }
        val cardBgUri = ExternalMediaMetadataHelper.resolveExternalBackgroundUri(currentSong, settings)
        val songId = currentSong?.id ?: player.currentMediaItem?.mediaId?.toLongOrNull() ?: -1L

        val expandedBgBitmap = getOrRenderCardBackground(
            songId = songId,
            bgUri = cardBgUri,
            widthPx = 360,
            heightPx = 180,
            cornerRadiusPx = 24f,
            accentArgb = accentArgb
        )
        val compactBgBitmap = getOrRenderCardBackground(
            songId = songId,
            bgUri = cardBgUri,
            widthPx = 300,
            heightPx = 60,
            cornerRadiusPx = 14f,
            accentArgb = accentArgb
        )

        val useDarkCardForeground = isDark || expandedBgBitmap != null || compactBgBitmap != null
        val foregroundAccentArgb = ExternalMediaMetadataHelper.resolveAccentArgb(
            settings.accentOption,
            useDarkCardForeground
        )

        val artworkBitmap = getOrRenderArtwork(songId, effectiveArtUri, foregroundAccentArgb, useDarkCardForeground)
        val progressPermille = (progressFraction * 1000f).toInt().coerceIn(0, 1000)
        val metrics = context.resources.displayMetrics
        val density = metrics.density.coerceAtLeast(1f)
        val screenWidthDp = (metrics.widthPixels / density).coerceAtLeast(280f)
        val notifTrackWidthDp = (screenWidthDp - 68f).coerceIn(180f, 360f)
        val maxHorseTravelPx = ((notifTrackWidthDp - 52f).coerceAtLeast(80f) * density).toInt()
        val notifHorseLeftPx = (maxHorseTravelPx * progressFraction).toInt().coerceIn(0, maxHorseTravelPx)
        val animVis = if (isPlaying) android.view.View.VISIBLE else android.view.View.GONE
        val pausedVis = if (isPlaying) android.view.View.GONE else android.view.View.VISIBLE

        val bgDrawable = when (settings.themeAtmosphere) {
            ThemeAtmosphere.MIDNIGHT_VIOLET -> R.drawable.widget_karluk_bg_violet
            ThemeAtmosphere.ROYAL_OCEAN -> R.drawable.widget_karluk_bg_ocean
            ThemeAtmosphere.SILVER_FROST -> R.drawable.widget_karluk_bg_light
            ThemeAtmosphere.DEEP_NAVY -> R.drawable.widget_karluk_bg_navy
        }

        val primaryTextColor = if (useDarkCardForeground) 0xFFF5FAFF.toInt() else 0xFF0E204B.toInt()
        val secondaryTextColor = if (useDarkCardForeground) 0xCCDCEBFF.toInt() else 0xCC28427A.toInt()
        val timeTextColor = if (useDarkCardForeground) 0xDDE6F2FF.toInt() else 0xCC1E356B.toInt()
        val inactiveIconTint = if (useDarkCardForeground) 0xBBE0EEFF.toInt() else 0xAA243D75.toInt()
        val favIconTint = if (isFavorite) 0xFFFF5277.toInt() else inactiveIconTint

        val prevPendingIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_SEEK_TO_PREVIOUS.toLong()
        )
        val playPausePendingIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_PLAY_PAUSE.toLong()
        )
        val nextPendingIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_SEEK_TO_NEXT.toLong()
        )
        val favPendingIntent = actionFactory.createCustomAction(
            mediaSession,
            IconCompat.createWithResource(
                context,
                if (isFavorite) R.drawable.ic_karluk_fav_filled else R.drawable.ic_karluk_fav_outline
            ),
            localizedCtx.getString(
                if (isFavorite) R.string.notif_favorite_remove else R.string.notif_favorite_add
            ),
            KarlukPlaybackService.ACTION_TOGGLE_FAVORITE,
            Bundle.EMPTY
        ).actionIntent
        val shufflePendingIntent = actionFactory.createCustomAction(
            mediaSession,
            IconCompat.createWithResource(context, R.drawable.ic_karluk_shuffle),
            localizedCtx.getString(R.string.notif_shuffle),
            KarlukPlaybackService.ACTION_TOGGLE_SHUFFLE,
            Bundle.EMPTY
        ).actionIntent
        val repeatIconRes = if (repeatModeOption == RepeatModeOption.ONE) {
            R.drawable.ic_karluk_repeat_one
        } else {
            R.drawable.ic_karluk_repeat
        }
        val repeatPendingIntent = actionFactory.createCustomAction(
            mediaSession,
            IconCompat.createWithResource(context, repeatIconRes),
            localizedCtx.getString(R.string.notif_repeat),
            KarlukPlaybackService.ACTION_CYCLE_REPEAT,
            Bundle.EMPTY
        ).actionIntent

        val customNotification = runCatching {
            val expandedViews = RemoteViews(context.packageName, R.layout.notification_karluk_expanded).apply {
                if (expandedBgBitmap != null) {
                    setImageViewBitmap(R.id.notif_bg_image, expandedBgBitmap)
                } else {
                    setImageViewResource(R.id.notif_bg_image, bgDrawable)
                }

                setTextViewText(R.id.notif_title, title)
                setTextColor(R.id.notif_title, primaryTextColor)
                setTextViewText(R.id.notif_subtitle, subtitle)
                setTextColor(R.id.notif_subtitle, secondaryTextColor)
                setTextViewText(R.id.notif_format_badge, formatLabel)
                setTextColor(R.id.notif_format_badge, foregroundAccentArgb)

                setChronometer(
                    R.id.notif_time_current,
                    SystemClock.elapsedRealtime() - posMs,
                    null,
                    isPlaying
                )
                setTextColor(R.id.notif_time_current, timeTextColor)
                setTextViewText(R.id.notif_time_total, FormatUtils.formatDuration(durMs))
                setTextColor(R.id.notif_time_total, secondaryTextColor)

                if (artworkBitmap != null) {
                    setImageViewBitmap(R.id.notif_artwork, artworkBitmap)
                }
                setViewVisibility(R.id.notif_sparrow_anim, animVis)
                setViewVisibility(R.id.notif_sparrow_paused, pausedVis)
                setViewVisibility(R.id.notif_horseman_anim, animVis)
                setViewVisibility(R.id.notif_horseman_paused, pausedVis)
                setProgressBar(R.id.notif_progress_road, 1000, progressPermille, false)
                setViewPadding(R.id.notif_horseman_lane, notifHorseLeftPx, 0, 0, 0)

                setImageViewResource(
                    R.id.notif_btn_fav,
                    if (isFavorite) R.drawable.ic_karluk_fav_filled else R.drawable.ic_karluk_fav_outline
                )
                setInt(R.id.notif_btn_fav, "setColorFilter", favIconTint)

                setImageViewResource(
                    R.id.notif_btn_play_pause,
                    if (isPlaying) R.drawable.ic_karluk_pause else R.drawable.ic_karluk_play
                )
                setInt(R.id.notif_btn_play_pause, "setColorFilter", Color.WHITE)
                setInt(R.id.notif_btn_prev, "setColorFilter", primaryTextColor)
                setInt(R.id.notif_btn_next, "setColorFilter", primaryTextColor)
                setInt(
                    R.id.notif_btn_shuffle,
                    "setColorFilter",
                    if (shuffleEnabled) foregroundAccentArgb else inactiveIconTint
                )
                setImageViewResource(R.id.notif_btn_repeat, repeatIconRes)
                setInt(
                    R.id.notif_btn_repeat,
                    "setColorFilter",
                    if (repeatModeOption == RepeatModeOption.OFF) inactiveIconTint else foregroundAccentArgb
                )

                setOnClickPendingIntent(R.id.notif_btn_fav, favPendingIntent)
                setOnClickPendingIntent(R.id.notif_btn_shuffle, shufflePendingIntent)
                setOnClickPendingIntent(R.id.notif_btn_prev, prevPendingIntent)
                setOnClickPendingIntent(R.id.notif_btn_play_pause, playPausePendingIntent)
                setOnClickPendingIntent(R.id.notif_btn_next, nextPendingIntent)
                setOnClickPendingIntent(R.id.notif_btn_repeat, repeatPendingIntent)
            }

            val compactViews = RemoteViews(context.packageName, R.layout.notification_karluk_compact).apply {
                if (compactBgBitmap != null) {
                    setImageViewBitmap(R.id.notif_compact_bg_image, compactBgBitmap)
                } else {
                    setImageViewResource(R.id.notif_compact_bg_image, bgDrawable)
                }

                setTextViewText(R.id.notif_compact_title, title)
                setTextColor(R.id.notif_compact_title, primaryTextColor)
                setTextViewText(R.id.notif_compact_subtitle, artist)
                setTextColor(R.id.notif_compact_subtitle, secondaryTextColor)

                if (artworkBitmap != null) {
                    setImageViewBitmap(R.id.notif_compact_artwork, artworkBitmap)
                }
                setViewVisibility(R.id.notif_compact_sparrow_anim, animVis)
                setViewVisibility(R.id.notif_compact_sparrow_paused, pausedVis)
                setViewVisibility(R.id.notif_compact_horse_anim, animVis)
                setViewVisibility(R.id.notif_compact_horse_paused, pausedVis)

                setImageViewResource(
                    R.id.notif_compact_btn_play_pause,
                    if (isPlaying) R.drawable.ic_karluk_pause else R.drawable.ic_karluk_play
                )
                setInt(R.id.notif_compact_btn_play_pause, "setColorFilter", Color.WHITE)
                setInt(R.id.notif_compact_btn_prev, "setColorFilter", primaryTextColor)
                setInt(R.id.notif_compact_btn_next, "setColorFilter", primaryTextColor)

                setOnClickPendingIntent(R.id.notif_compact_btn_prev, prevPendingIntent)
                setOnClickPendingIntent(R.id.notif_compact_btn_play_pause, playPausePendingIntent)
                setOnClickPendingIntent(R.id.notif_compact_btn_next, nextPendingIntent)
            }

            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_karluk_notification)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(mediaSession.sessionActivity)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(compactViews)
                .setCustomBigContentView(expandedViews)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(isPlaying)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        }.getOrElse {
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_karluk_notification)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(mediaSession.sessionActivity)
                .addAction(
                    NotificationCompat.Action(
                        R.drawable.ic_karluk_prev,
                        localizedCtx.getString(R.string.notif_previous),
                        prevPendingIntent
                    )
                )
                .addAction(
                    NotificationCompat.Action(
                        if (isPlaying) R.drawable.ic_karluk_pause else R.drawable.ic_karluk_play,
                        localizedCtx.getString(R.string.action_play),
                        playPausePendingIntent
                    )
                )
                .addAction(
                    NotificationCompat.Action(
                        R.drawable.ic_karluk_next,
                        localizedCtx.getString(R.string.notif_next),
                        nextPendingIntent
                    )
                )
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(isPlaying)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        }

        return MediaNotification(NOTIFICATION_ID, customNotification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean = false

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "karluk_playback_channel"
    }
}
