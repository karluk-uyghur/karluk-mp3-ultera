package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.util.LruCache
import android.widget.RemoteViews
import java.util.concurrent.ConcurrentHashMap
import com.example.KarlukMp3ProApp
import com.example.MainActivity
import com.example.R
import com.example.core.common.FormatUtils
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.domain.model.ThemeAtmosphere
import com.example.localization.LocaleHelper
import com.example.playback.external.ExternalMediaMetadataHelper
import com.example.playback.service.KarlukPlaybackService
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Glassmorphic Home Screen Widget featuring Karluk MP3 Pro's dual mascots:
 * - Eurasian Sparrow (قۇشقاچ) soaring/perched on the 16-band spectrum analyzer
 * - Warrior Horseman (چەۋەنداز) galloping along the Nasheed progress road
 *
 * Uses LruCache for Nasheed cover/background bitmaps and AppWidgetManager.partiallyUpdateAppWidget()
 * for animation frames so MIUI/stock launchers animate smoothly with zero background flicker
 * and zero repeated disk image decoding.
 */
class KarlukPlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        appWidgetIds.forEach { id ->
            widgetWidthDpCache.remove(id)
            lastPartialStates.remove(id)
        }
        requestUpdate(context.applicationContext, forceFull = true)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        widgetWidthDpCache.remove(appWidgetId)
        lastPartialStates.remove(appWidgetId)
        requestUpdate(context.applicationContext, forceFull = true)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { id ->
            widgetWidthDpCache.remove(id)
            lastPartialStates.remove(id)
        }
        lastFullSignature = null
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        lastFullSignature = null
        widgetWidthDpCache.clear()
        lastPartialStates.clear()
        widgetBgCache.evictAll()
        widgetArtworkCache.evictAll()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action !in CONTROL_ACTIONS) return

        val appCtx = context.applicationContext
        val container = (appCtx as? KarlukMp3ProApp)?.container ?: return
        val pendingResult = goAsync()

        widgetScope.launch {
            try {
                when (action) {
                    ACTION_PLAY_PAUSE -> {
                        container.playbackController.restoreSavedQueueIfEmpty()
                        withContext(Dispatchers.Main.immediate) {
                            container.playbackController.togglePlayPause()
                        }
                    }
                    ACTION_NEXT -> {
                        container.playbackController.restoreSavedQueueIfEmpty()
                        withContext(Dispatchers.Main.immediate) {
                            container.playbackController.skipToNext()
                        }
                    }
                    ACTION_PREV -> {
                        container.playbackController.restoreSavedQueueIfEmpty()
                        withContext(Dispatchers.Main.immediate) {
                            container.playbackController.skipToPrevious()
                        }
                    }
                    ACTION_TOGGLE_FAV -> {
                        val songId = container.playbackController.playbackState.value.currentSong?.id
                            ?: container.preferencesRepository.getLastSongIdSync().takeIf { it > 0L }
                        if (songId != null && songId > 0L) {
                            container.musicRepository.toggleFavorite(songId)
                            container.playbackController.refreshSongFromRepository(songId)
                        }
                    }
                    ACTION_TOGGLE_SHUFFLE -> {
                        withContext(Dispatchers.Main.immediate) {
                            container.playbackController.toggleShuffle()
                        }
                    }
                    ACTION_CYCLE_REPEAT -> {
                        withContext(Dispatchers.Main.immediate) {
                            container.playbackController.cycleRepeatMode()
                        }
                    }
                }
            } finally {
                requestUpdate(appCtx, forceFull = true)
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.karluk.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.karluk.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.example.karluk.widget.ACTION_PREV"
        const val ACTION_TOGGLE_FAV = "com.example.karluk.widget.ACTION_TOGGLE_FAV"
        const val ACTION_TOGGLE_SHUFFLE = "com.example.karluk.widget.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.example.karluk.widget.ACTION_CYCLE_REPEAT"

        private val CONTROL_ACTIONS = setOf(
            ACTION_PLAY_PAUSE,
            ACTION_NEXT,
            ACTION_PREV,
            ACTION_TOGGLE_FAV,
            ACTION_TOGGLE_SHUFFLE,
            ACTION_CYCLE_REPEAT
        )

        private val widgetExceptionHandler = CoroutineExceptionHandler { _, _ -> }
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + widgetExceptionHandler)

        private val isUpdating = AtomicBoolean(false)
        private val pendingReschedule = AtomicBoolean(false)
        private val pendingForceFull = AtomicBoolean(false)

        private data class PartialWidgetState(
            val formattedTime: String,
            val progressPermille: Int,
            val horseLeftPx: Int
        )

        @Volatile
        private var lastFullSignature: String? = null

        private val widgetWidthDpCache = ConcurrentHashMap<Int, Int>()
        private val lastPartialStates = ConcurrentHashMap<Int, PartialWidgetState>()

        private val widgetBgCache = object : LruCache<String, Bitmap>(3) {
            override fun sizeOf(key: String, value: Bitmap): Int = 1
        }
        private val widgetArtworkCache = object : LruCache<String, Bitmap>(4) {
            override fun sizeOf(key: String, value: Bitmap): Int = 1
        }

        fun invalidateArtworkCaches() {
            lastFullSignature = null
            lastPartialStates.clear()
            widgetBgCache.evictAll()
            widgetArtworkCache.evictAll()
        }

        fun hasPlacedWidgets(context: Context): Boolean {
            return runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, KarlukPlayerWidgetProvider::class.java)
                )
                ids != null && ids.isNotEmpty()
            }.getOrDefault(false)
        }

        fun requestUpdate(context: Context, forceFull: Boolean = false) {
            val appCtx = context.applicationContext
            if (!hasPlacedWidgets(appCtx)) return
            if (forceFull) {
                pendingForceFull.set(true)
            }

            if (!isUpdating.compareAndSet(false, true)) {
                pendingReschedule.set(true)
                return
            }

            widgetScope.launch {
                try {
                    do {
                        val doForceFull = pendingForceFull.getAndSet(false)
                        pendingReschedule.set(false)
                        performUpdate(appCtx, forceFull = doForceFull)
                    } while (pendingReschedule.get() && hasPlacedWidgets(appCtx))
                } finally {
                    isUpdating.set(false)
                    if (pendingReschedule.compareAndSet(true, false) && hasPlacedWidgets(appCtx)) {
                        requestUpdate(appCtx, forceFull = pendingForceFull.getAndSet(false))
                    }
                }
            }
        }

        /**
         * Lightweight animation frame trigger: drops silently if a frame is already in flight
         * so Launcher Binder IPC never builds a backlog.
         */
        fun requestAnimationFrame(context: Context) {
            val appCtx = context.applicationContext
            if (!hasPlacedWidgets(appCtx)) return
            if (!isUpdating.compareAndSet(false, true)) return

            widgetScope.launch {
                try {
                    val doForceFull = pendingForceFull.getAndSet(false)
                    pendingReschedule.set(false)
                    performUpdate(appCtx, forceFull = doForceFull)
                } finally {
                    isUpdating.set(false)
                    if (pendingReschedule.compareAndSet(true, false) && hasPlacedWidgets(appCtx)) {
                        requestUpdate(appCtx, forceFull = pendingForceFull.getAndSet(false))
                    }
                }
            }
        }

        private fun getOrRenderCachedCardBg(
            context: Context,
            bgUri: String?,
            accentArgb: Int,
            isDark: Boolean
        ): Bitmap? {
            val key = "${bgUri ?: "karluk_intro_bg"}|$accentArgb|$isDark"
            widgetBgCache.get(key)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
            val rendered = runCatching {
                if (!bgUri.isNullOrBlank()) {
                    KarlukExternalArtworkRenderer.renderRoundedCardBackgroundBitmap(
                        context = context,
                        artworkUri = bgUri,
                        widthPx = 400,
                        heightPx = 220,
                        cornerRadiusPx = 30f,
                        accentArgb = accentArgb
                    )
                } else {
                    KarlukExternalArtworkRenderer.renderDefaultCardBackgroundBitmap(
                        context = context,
                        widthPx = 400,
                        heightPx = 220,
                        cornerRadiusPx = 30f,
                        accentArgb = accentArgb,
                        isDark = isDark
                    )
                }
            }.getOrNull() ?: return null
            widgetBgCache.put(key, rendered)
            return rendered
        }

        private fun getOrRenderCachedArtwork(
            context: Context,
            songId: Long,
            artUri: String?,
            accentArgb: Int,
            isDark: Boolean
        ): Bitmap? {
            val key = "$songId|${artUri ?: "karluk_default"}|$accentArgb|$isDark"
            widgetArtworkCache.get(key)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
            val rendered = runCatching {
                KarlukExternalArtworkRenderer.renderRoundedArtworkBitmap(
                    context = context,
                    artworkUri = artUri,
                    sizePx = 128,
                    accentArgb = accentArgb,
                    isDark = isDark
                )
            }.getOrNull() ?: return null
            widgetArtworkCache.put(key, rendered)
            return rendered
        }

        private fun computeHorsemanLeftPaddingPx(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int,
            progressFraction: Float
        ): Int {
            val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val cacheKey = if (isLandscape) -widgetId - 1 else widgetId
            val widthDp = widgetWidthDpCache[cacheKey] ?: run {
                val opts = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                val key = if (isLandscape) {
                    AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                } else {
                    AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                }
                val resolved = opts?.getInt(key, 280)?.takeIf { it > 100 } ?: 280
                widgetWidthDpCache[cacheKey] = resolved
                resolved
            }
            val density = context.resources.displayMetrics.density
            // Root LinearLayout uses paddingStart=12dp + paddingEnd=12dp (24dp) and Horseman sprite is 52dp wide
            val trackWidthDp = (widthDp - 24f).coerceAtLeast(120f)
            val maxTravelPx = ((trackWidthDp - 52f).coerceAtLeast(0f) * density).toInt()
            return (maxTravelPx * progressFraction.coerceIn(0f, 1f)).toInt().coerceIn(0, maxTravelPx)
        }

        private suspend fun performUpdate(context: Context, forceFull: Boolean) {
            val appWidgetManager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val widgetIds = runCatching {
                appWidgetManager.getAppWidgetIds(ComponentName(context, KarlukPlayerWidgetProvider::class.java))
            }.getOrNull()
            if (widgetIds == null || widgetIds.isEmpty()) return

            val container = (context as? KarlukMp3ProApp)?.container ?: return
            val settings = container.preferencesRepository.getInitialSettingsSync()
            val playback = container.playbackController.playbackState.value
            val posPair = container.playbackController.playbackPositionFlow.value
            val serviceSnapshot = KarlukPlaybackService.liveSnapshot

            val resolvedSongId = serviceSnapshot?.songId ?: playback.currentSong?.id
            val currentSong: Song? = when {
                resolvedSongId != null && playback.currentSong?.id == resolvedSongId -> playback.currentSong
                resolvedSongId != null && resolvedSongId > 0L -> {
                    runCatching { container.musicRepository.getSongById(resolvedSongId) }.getOrNull()
                        ?: playback.currentSong
                }
                playback.currentSong != null -> playback.currentSong
                else -> {
                    val lastId = container.preferencesRepository.getLastSongIdSync()
                    if (lastId > 0L) {
                        runCatching { container.musicRepository.getSongById(lastId) }.getOrNull()
                    } else {
                        null
                    }
                }
            }

            val localizedCtx = LocaleHelper.wrapContext(context, settings.language)
            val isDark = settings.themeAtmosphere != ThemeAtmosphere.SILVER_FROST
            val accentArgb = ExternalMediaMetadataHelper.resolveAccentArgb(settings.accentOption, isDark)

            val title = currentSong?.title?.takeIf { it.isNotBlank() }
                ?: localizedCtx.getString(R.string.app_name)
            val subtitle = if (currentSong != null) {
                val artist = ExternalMediaMetadataHelper.localizeArtist(context, currentSong.artist, settings.language)
                val album = ExternalMediaMetadataHelper.localizeAlbum(context, currentSong.album, settings.language)
                "$artist • $album"
            } else {
                localizedCtx.getString(R.string.widget_karluk_description)
            }
            val formatLabel = currentSong?.formatLabel?.takeIf { it.isNotBlank() } ?: "PRO"

            val posMs = when {
                serviceSnapshot != null -> serviceSnapshot.positionMs.coerceAtLeast(0L)
                playback.currentSong != null -> posPair.first.coerceAtLeast(0L)
                else -> container.preferencesRepository.getLastPositionMsSync()
            }
            val durMs = when {
                serviceSnapshot != null && serviceSnapshot.durationMs > 0L -> serviceSnapshot.durationMs
                playback.currentSong != null -> posPair.second.takeIf { it > 0L } ?: currentSong?.duration ?: 0L
                else -> currentSong?.duration ?: 0L
            }
            val isPlaying = serviceSnapshot?.isPlaying ?: playback.isPlaying
            val shuffleEnabled = serviceSnapshot?.shuffleEnabled ?: playback.shuffleEnabled
            val repeatMode = serviceSnapshot?.repeatMode ?: playback.repeatMode
            val progressFraction = if (durMs > 0L) {
                (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val progressPermille = (progressFraction * 1000f).toInt().coerceIn(0, 1000)

            val effectiveArtUri = currentSong?.let { ExternalMediaMetadataHelper.resolveEffectiveArtworkUri(it) }
            val cardBgUri = ExternalMediaMetadataHelper.resolveExternalBackgroundUri(currentSong, settings)
            val songId = currentSong?.id ?: -1L
            val widgetIdsKey = widgetIds.joinToString(",")
            val formattedTotalTime = FormatUtils.formatDuration(durMs)
            val staticSignature = buildString {
                append(widgetIdsKey).append('|')
                append(songId).append('|')
                append(title).append('|')
                append(subtitle).append('|')
                append(formatLabel).append('|')
                append(formattedTotalTime).append('|')
                append(isPlaying).append('|')
                append(currentSong?.isFavorite == true).append('|')
                append(shuffleEnabled).append('|')
                append(repeatMode.name).append('|')
                append(settings.language.code).append('|')
                append(settings.themeAtmosphere.id).append('|')
                append(settings.accentOption.id).append('|')
                append(effectiveArtUri.orEmpty()).append('|')
                append(cardBgUri.orEmpty())
            }

            // Lightweight diff-only partial update during playback (zero Bitmaps, zero redundant relayouts)
            val canPartialUpdate = !forceFull && lastFullSignature == staticSignature
            if (canPartialUpdate) {
                val formattedTime = FormatUtils.formatDuration(posMs)
                var allUpdated = true
                for (widgetId in widgetIds) {
                    val horseLeftPx = computeHorsemanLeftPaddingPx(context, appWidgetManager, widgetId, progressFraction)
                    val nextState = PartialWidgetState(formattedTime, progressPermille, horseLeftPx)
                    val prevState = lastPartialStates[widgetId]
                    if (prevState == nextState) continue

                    val partialViews = RemoteViews(context.packageName, R.layout.widget_karluk_player).apply {
                        if (prevState == null || prevState.formattedTime != formattedTime) {
                            setTextViewText(R.id.widget_time_current, formattedTime)
                        }
                        if (prevState == null || prevState.progressPermille != progressPermille) {
                            setProgressBar(R.id.widget_progress_road, 1000, progressPermille, false)
                        }
                        if (prevState == null || prevState.horseLeftPx != horseLeftPx) {
                            setViewPadding(R.id.widget_horseman_lane, horseLeftPx, 0, 0, 0)
                        }
                    }
                    val ok = runCatching {
                        appWidgetManager.partiallyUpdateAppWidget(widgetId, partialViews)
                        true
                    }.getOrDefault(false)
                    if (ok) {
                        lastPartialStates[widgetId] = nextState
                    } else {
                        allUpdated = false
                    }
                }
                if (allUpdated) return
            }

            val widgetBgBitmap = getOrRenderCachedCardBg(context, cardBgUri, accentArgb, isDark)
            val useDarkCardForeground = isDark || widgetBgBitmap != null
            val foregroundAccentArgb = ExternalMediaMetadataHelper.resolveAccentArgb(
                settings.accentOption,
                useDarkCardForeground
            )

            val artworkBitmap = getOrRenderCachedArtwork(
                context = context,
                songId = songId,
                artUri = effectiveArtUri,
                accentArgb = foregroundAccentArgb,
                isDark = useDarkCardForeground
            )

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
            val favIconTint = if (currentSong?.isFavorite == true) 0xFFFF5277.toInt() else inactiveIconTint

            val animVis = if (isPlaying) android.view.View.VISIBLE else android.view.View.GONE
            val pausedVis = if (isPlaying) android.view.View.GONE else android.view.View.VISIBLE

            val openAppIntent = createOpenAppPendingIntent(context)
            val favIntent = createActionPendingIntent(context, ACTION_TOGGLE_FAV, 101)
            val shuffleIntent = createActionPendingIntent(context, ACTION_TOGGLE_SHUFFLE, 102)
            val prevIntent = createActionPendingIntent(context, ACTION_PREV, 103)
            val playPauseIntent = createActionPendingIntent(context, ACTION_PLAY_PAUSE, 104)
            val nextIntent = createActionPendingIntent(context, ACTION_NEXT, 105)
            val repeatIntent = createActionPendingIntent(context, ACTION_CYCLE_REPEAT, 106)

            val repeatIconRes = when (repeatMode) {
                RepeatModeOption.ONE -> R.drawable.ic_karluk_repeat_one
                RepeatModeOption.ALL, RepeatModeOption.OFF -> R.drawable.ic_karluk_repeat
            }
            val repeatTint = when (repeatMode) {
                RepeatModeOption.OFF -> inactiveIconTint
                RepeatModeOption.ALL, RepeatModeOption.ONE -> foregroundAccentArgb
            }

            var allFullUpdated = true
            for (widgetId in widgetIds) {
                val horseLeftPx = computeHorsemanLeftPaddingPx(context, appWidgetManager, widgetId, progressFraction)
                val views = RemoteViews(context.packageName, R.layout.widget_karluk_player).apply {
                    if (widgetBgBitmap != null) {
                        setImageViewBitmap(R.id.widget_bg_image, widgetBgBitmap)
                    } else {
                        setImageViewResource(R.id.widget_bg_image, bgDrawable)
                    }

                    setTextViewText(R.id.widget_title, title)
                    setTextColor(R.id.widget_title, primaryTextColor)

                    setTextViewText(R.id.widget_subtitle, subtitle)
                    setTextColor(R.id.widget_subtitle, secondaryTextColor)

                    setTextViewText(R.id.widget_format_badge, formatLabel)
                    setTextColor(R.id.widget_format_badge, foregroundAccentArgb)

                    setTextViewText(R.id.widget_time_current, FormatUtils.formatDuration(posMs))
                    setTextColor(R.id.widget_time_current, timeTextColor)
                    setTextViewText(R.id.widget_time_total, FormatUtils.formatDuration(durMs))
                    setTextColor(R.id.widget_time_total, secondaryTextColor)

                    if (artworkBitmap != null) {
                        setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
                    }

                    // Native Launcher-thread animations (Sparrow+Spectrum & Galloping Horseman)
                    setViewVisibility(R.id.widget_sparrow_anim, animVis)
                    setViewVisibility(R.id.widget_sparrow_paused, pausedVis)
                    setViewVisibility(R.id.widget_horseman_anim, animVis)
                    setViewVisibility(R.id.widget_horseman_paused, pausedVis)
                    setProgressBar(R.id.widget_progress_road, 1000, progressPermille, false)
                    setViewPadding(R.id.widget_horseman_lane, horseLeftPx, 0, 0, 0)

                    // Favorite heart
                    val isFav = currentSong?.isFavorite == true
                    setImageViewResource(
                        R.id.widget_btn_fav,
                        if (isFav) R.drawable.ic_karluk_fav_filled else R.drawable.ic_karluk_fav_outline
                    )
                    setInt(R.id.widget_btn_fav, "setColorFilter", favIconTint)

                    // Play / Pause orb
                    setImageViewResource(
                        R.id.widget_btn_play_pause,
                        if (isPlaying) R.drawable.ic_karluk_pause else R.drawable.ic_karluk_play
                    )
                    setInt(R.id.widget_btn_play_pause, "setColorFilter", Color.WHITE)

                    // Prev / Next
                    setInt(R.id.widget_btn_prev, "setColorFilter", primaryTextColor)
                    setInt(R.id.widget_btn_next, "setColorFilter", primaryTextColor)

                    // Shuffle
                    setInt(
                        R.id.widget_btn_shuffle,
                        "setColorFilter",
                        if (shuffleEnabled) foregroundAccentArgb else inactiveIconTint
                    )

                    // Repeat
                    setImageViewResource(R.id.widget_btn_repeat, repeatIconRes)
                    setInt(R.id.widget_btn_repeat, "setColorFilter", repeatTint)

                    // Click targets
                    setOnClickPendingIntent(R.id.widget_artwork, openAppIntent)
                    setOnClickPendingIntent(R.id.widget_header_row, openAppIntent)
                    setOnClickPendingIntent(R.id.widget_mascot_stage, openAppIntent)

                    setOnClickPendingIntent(R.id.widget_btn_fav, favIntent)
                    setOnClickPendingIntent(R.id.widget_btn_shuffle, shuffleIntent)
                    setOnClickPendingIntent(R.id.widget_btn_prev, prevIntent)
                    setOnClickPendingIntent(R.id.widget_btn_play_pause, playPauseIntent)
                    setOnClickPendingIntent(R.id.widget_btn_next, nextIntent)
                    setOnClickPendingIntent(R.id.widget_btn_repeat, repeatIntent)
                }

                val ok = runCatching {
                    appWidgetManager.updateAppWidget(widgetId, views)
                    true
                }.getOrDefault(false)
                if (ok) {
                    lastPartialStates[widgetId] = PartialWidgetState(
                        formattedTime = FormatUtils.formatDuration(posMs),
                        progressPermille = progressPermille,
                        horseLeftPx = horseLeftPx
                    )
                } else {
                    allFullUpdated = false
                }
            }
            if (allFullUpdated) {
                lastFullSignature = staticSignature
            }
        }

        private fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(KarlukPlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
            }
            return PendingIntent.getActivity(
                context,
                100,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun createActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, KarlukPlayerWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
