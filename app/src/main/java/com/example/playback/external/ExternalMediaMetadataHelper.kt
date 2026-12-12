package com.example.playback.external

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.LruCache
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.R
import com.example.domain.model.AccentOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.Song
import com.example.domain.model.ThemeAtmosphere
import com.example.domain.model.UserSettings
import com.example.localization.LocaleHelper
import com.example.widget.KarlukExternalArtworkRenderer
import java.io.ByteArrayOutputStream

/**
 * Resolves localized track metadata and Notification/Lock-Screen/Bluetooth artwork bytes for external
 * OS media surfaces so in-app edits (custom song cover, renamed title, favorite, localized unknown artist)
 * immediately reflect outside the app without Binder permission or IPC size failures.
 */
object ExternalMediaMetadataHelper {

    const val EXTRA_FORMAT_LABEL = "format"
    const val EXTRA_IS_FAVORITE = "is_favorite"

    private const val MAX_ARTWORK_DIM_PX = 512
    private const val ARTWORK_JPEG_QUALITY = 88

    private val artworkBytesCache = object : LruCache<String, ByteArray>(10) {
        override fun sizeOf(key: String, value: ByteArray): Int = 1
    }

    fun resolveDisplayArtist(rawArtist: String, unknownArtistLabel: String): String {
        val trimmed = rawArtist.trim()
        return if (trimmed.isBlank() ||
            trimmed.equals("Unknown Artist", ignoreCase = true) ||
            trimmed.equals("<unknown>", ignoreCase = true)
        ) {
            unknownArtistLabel
        } else {
            trimmed
        }
    }

    fun resolveDisplayAlbum(rawAlbum: String, unknownAlbumLabel: String): String {
        val trimmed = rawAlbum.trim()
        return if (trimmed.isBlank() ||
            trimmed.equals("Unknown Album", ignoreCase = true) ||
            trimmed.equals("<unknown>", ignoreCase = true)
        ) {
            unknownAlbumLabel
        } else {
            trimmed
        }
    }

    /**
     * Prioritizes user-picked custom Nasheed background over embedded/MediaStore album art.
     */
    fun resolveEffectiveArtworkUri(song: Song): String? {
        return song.customBackgroundUri?.takeIf { it.isNotBlank() }
            ?: song.artworkUri?.takeIf { it.isNotBlank() }
    }

    /**
     * Resolves the card background image for external surfaces (Home Screen Widget & Notification):
     * Nasheed's custom photo -> Nasheed's embedded/MediaStore cover -> user's global custom background.
     */
    fun resolveExternalBackgroundUri(song: Song?, settings: UserSettings): String? {
        return song?.customBackgroundUri?.takeIf { it.isNotBlank() }
            ?: song?.artworkUri?.takeIf { it.isNotBlank() }
            ?: settings.customBackgroundUri?.takeIf { it.isNotBlank() }
    }

    fun buildMetadataSignature(song: Song, language: AppLanguage): String {
        return "${song.id}|${song.title}|${song.artist}|${song.album}|${resolveEffectiveArtworkUri(song).orEmpty()}|${song.isFavorite}|${language.code}"
    }

    fun localizeArtist(context: Context, rawArtist: String, language: AppLanguage): String {
        val localizedCtx = LocaleHelper.wrapContext(context, language)
        val unknownLabel = localizedCtx.getString(R.string.unknown_artist)
        return resolveDisplayArtist(rawArtist, unknownLabel)
    }

    fun localizeAlbum(context: Context, rawAlbum: String, language: AppLanguage): String {
        val localizedCtx = LocaleHelper.wrapContext(context, language)
        val unknownLabel = localizedCtx.getString(R.string.unknown_album)
        return resolveDisplayAlbum(rawAlbum, unknownLabel)
    }

    fun resolveAccentArgb(accentOption: AccentOption, isDark: Boolean): Int {
        return when (accentOption) {
            AccentOption.CYAN -> if (isDark) 0xFF00D4FF.toInt() else 0xFF0088CC.toInt()
            AccentOption.ROYAL_BLUE -> 0xFF2D7DFF.toInt()
            AccentOption.VIOLET -> 0xFF9162FF.toInt()
            AccentOption.EMERALD -> 0xFF14E39D.toInt()
        }
    }

    fun invalidateSongArtwork(songId: Long) {
        val prefix = "${songId}|"
        val snapshotKeys = artworkBytesCache.snapshot().keys
        snapshotKeys.forEach { key ->
            if (key.startsWith(prefix)) {
                artworkBytesCache.remove(key)
            }
        }
    }

    fun clearArtworkCache() {
        artworkBytesCache.evictAll()
    }

    /**
     * Loads and compresses the active Nasheed's artwork into a compact JPEG ByteArray on a worker thread.
     * Falls back to Karluk's Horseman & Sparrow emblem cover if no custom/embedded image exists.
     */
    fun loadNotificationArtworkBytes(
        context: Context,
        song: Song,
        settings: UserSettings
    ): ByteArray? {
        val effectiveUri = resolveEffectiveArtworkUri(song)
        val isDark = settings.themeAtmosphere != ThemeAtmosphere.SILVER_FROST
        val accentArgb = resolveAccentArgb(settings.accentOption, isDark)
        val cacheKey = "${song.id}|${effectiveUri ?: "karluk_default"}|$accentArgb|$isDark"

        artworkBytesCache.get(cacheKey)?.let { cached ->
            return cached
        }

        val bitmap: Bitmap = runCatching {
            KarlukExternalArtworkRenderer.decodeSquareArtwork(
                context = context,
                rawUri = effectiveUri,
                targetSizePx = MAX_ARTWORK_DIM_PX
            ) ?: KarlukExternalArtworkRenderer.renderDefaultCoverBitmap(
                context = context,
                sizePx = MAX_ARTWORK_DIM_PX,
                accentArgb = accentArgb,
                isDark = isDark
            )
        }.getOrNull() ?: return null

        val jpegBytes = runCatching {
            ByteArrayOutputStream().use { baos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, ARTWORK_JPEG_QUALITY, baos)
                baos.toByteArray()
            }
        }.getOrNull()

        bitmap.recycle()

        if (jpegBytes != null && jpegBytes.isNotEmpty()) {
            artworkBytesCache.put(cacheKey, jpegBytes)
        }
        return jpegBytes
    }

    /**
     * Builds a Media3 [MediaItem] with localized artist/album strings and optional embedded artwork bytes.
     * File-scheme URIs are never sent directly as artworkUri because SystemUI/MIUI cannot read private file:// paths.
     */
    fun buildMediaItem(
        context: Context,
        song: Song,
        language: AppLanguage,
        artworkBytes: ByteArray? = null
    ): MediaItem? = runCatching {
        val localizedArtist = localizeArtist(context, song.artist, language)
        val localizedAlbum = localizeAlbum(context, song.album, language)
        val effectiveUriStr = resolveEffectiveArtworkUri(song)

        val extras = Bundle().apply {
            putString(EXTRA_FORMAT_LABEL, song.formatLabel)
            putBoolean(EXTRA_IS_FAVORITE, song.isFavorite)
        }

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.title)
            .setDisplayTitle(song.title)
            .setArtist(localizedArtist)
            .setAlbumTitle(localizedAlbum)
            .setAlbumArtist(localizedArtist)
            .setExtras(extras)

        if (song.duration > 0L) {
            metadataBuilder.setDurationMs(song.duration)
        }

        if (artworkBytes != null && artworkBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        } else if (!effectiveUriStr.isNullOrBlank()) {
            val parsedArt = runCatching { Uri.parse(effectiveUriStr) }.getOrNull()
            if (parsedArt != null && parsedArt.scheme?.equals("content", ignoreCase = true) == true) {
                metadataBuilder.setArtworkUri(parsedArt)
            }
        }

        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(Uri.parse(song.uri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }.getOrNull()
}
