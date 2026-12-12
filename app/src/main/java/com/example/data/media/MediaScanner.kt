package com.example.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.data.database.LyricsEntity
import com.example.data.database.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

class MediaScanner(private val context: Context) {

    companion object {
        private const val MAX_ARTWORK_CACHE_FILES = 400
        private const val MAX_ARTWORK_CACHE_BYTES = 40L * 1024L * 1024L

        private val SUPPORTED_EXTENSIONS = setOf(
            "mp3", "opus", "aac", "m4a", "m4b", "m4r", "flac", "wav",
            "ogg", "oga", "webm", "3gp", "3gpp", "amr", "mid", "midi",
            "wma", "aiff", "aif", "alac", "ape", "wv", "mka", "spx",
            "mp2", "mpga", "caf", "ac3", "eac3"
        )
    }

    private val artworkCacheDir: File by lazy {
        File(context.cacheDir, "artwork_cache").apply { if (!exists()) mkdirs() }
    }

    fun getArtworkCacheBytes(): Long {
        return artworkCacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearArtworkCache() {
        artworkCacheDir.listFiles()?.forEach { it.delete() }
    }

    fun pruneArtworkCacheIfNeeded() {
        runCatching {
            val files = artworkCacheDir.listFiles()?.toList().orEmpty()
            if (files.isEmpty()) return
            val validFiles = mutableListOf<File>()
            var totalBytes = 0L
            for (file in files) {
                val len = file.length()
                if (len <= 0L) {
                    file.delete()
                } else {
                    validFiles.add(file)
                    totalBytes += len
                }
            }
            if (validFiles.size <= MAX_ARTWORK_CACHE_FILES && totalBytes <= MAX_ARTWORK_CACHE_BYTES) {
                return
            }
            val sortedOldestFirst = validFiles.sortedBy { it.lastModified() }
            var remainingCount = sortedOldestFirst.size
            var remainingBytes = totalBytes
            for (file in sortedOldestFirst) {
                if (remainingCount <= MAX_ARTWORK_CACHE_FILES && remainingBytes <= MAX_ARTWORK_CACHE_BYTES) {
                    break
                }
                val size = file.length()
                if (file.delete()) {
                    remainingCount--
                    remainingBytes = (remainingBytes - size).coerceAtLeast(0L)
                }
            }
        }
    }

    suspend fun scanMediaStore(): List<SongEntity> = withContext(Dispatchers.IO) {
        val requiredPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, requiredPerm) != PackageManager.PERMISSION_GRANTED) {
            return@withContext emptyList()
        }

        // Single directory listing for O(1) cache lookups instead of per-file stat / MediaMetadataRetriever I/O
        val existingArtFiles = runCatching { artworkCacheDir.list()?.toHashSet().orEmpty() }.getOrDefault(emptySet())
        val songs = mutableListOf<SongEntity>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.IS_RINGTONE)
            add(MediaStore.Audio.Media.IS_NOTIFICATION)
            add(MediaStore.Audio.Media.IS_ALARM)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                if (idCol < 0) return@withContext songs
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val displayCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val ringtoneCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
                val notifCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
                val alarmCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = if (displayCol >= 0) cursor.getString(displayCol).orEmpty() else ""
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                    val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L

                    val isRingtone = if (ringtoneCol >= 0) cursor.getInt(ringtoneCol) != 0 else false
                    val isNotif = if (notifCol >= 0) cursor.getInt(notifCol) != 0 else false
                    val isAlarm = if (alarmCol >= 0) cursor.getInt(alarmCol) != 0 else false
                    if (isRingtone || isNotif || isAlarm) continue

                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    if (!rawPath.isNullOrBlank() && (
                            rawPath.startsWith("/system/") ||
                            rawPath.startsWith("/product/") ||
                            rawPath.startsWith("/vendor/") ||
                            rawPath.startsWith("/apex/")
                        )
                    ) {
                        continue
                    }

                    val effectiveDisplayName = displayName.ifBlank {
                        rawPath?.substringAfterLast('/').orEmpty()
                    }
                    val ext = effectiveDisplayName.substringAfterLast('.', "").lowercase()
                    val isSupportedAudio = mimeType.startsWith("audio/") ||
                        mimeType == "application/ogg" ||
                        mimeType == "application/x-ogg" ||
                        mimeType == "application/x-flac" ||
                        ext in SUPPORTED_EXTENSIONS

                    // Skip empty placeholder entries that have neither size nor duration
                    if (!isSupportedAudio || (size <= 0L && duration <= 0L)) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val cachedArtName = "art_ms_${id}.jpg"
                    val artworkUri = if (cachedArtName in existingArtFiles) {
                        Uri.fromFile(File(artworkCacheDir, cachedArtName)).toString()
                    } else {
                        null
                    }

                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val folderPath = when {
                        !rawPath.isNullOrBlank() -> File(rawPath).parent ?: "Device"
                        !relPath.isNullOrBlank() -> relPath.trimEnd('/')
                        else -> "Audio"
                    }
                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Audio" }

                    val rawTitle = (if (titleCol >= 0) cursor.getString(titleCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: effectiveDisplayName.substringBeforeLast('.').ifBlank { "Nasheed" }
                    val artist = (if (artistCol >= 0) cursor.getString(artistCol) else null)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val album = (if (albumCol >= 0) cursor.getString(albumCol) else null)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Album"
                    val trackNum = if (trackCol >= 0) cursor.getInt(trackCol).takeIf { it > 0 } else null
                    val genre = if (genreCol >= 0) cursor.getString(genreCol)?.takeIf { it.isNotBlank() } else null

                    val isFilteredMusicTrack = AudioContentFilter.isExcludedMusicTrack(
                        title = rawTitle,
                        artist = artist,
                        album = album,
                        genre = genre,
                        displayName = effectiveDisplayName,
                        folderPath = folderPath
                    )

                    songs.add(
                        SongEntity(
                            id = id,
                            title = rawTitle,
                            artist = artist,
                            album = album,
                            duration = duration.coerceAtLeast(0L),
                            uri = contentUri.toString(),
                            mimeType = mimeType.ifBlank { guessMimeType(ext) },
                            formatLabel = resolveFormatLabel(ext, mimeType),
                            artworkUri = artworkUri,
                            fileSize = size,
                            dateAdded = (if (dateCol >= 0) cursor.getLong(dateCol) else 0L) * 1000L,
                            trackNumber = trackNum,
                            genre = genre,
                            folderPath = folderPath,
                            folderName = folderName,
                            isSafTrack = false,
                            isFilteredMusic = isFilteredMusicTrack,
                            isUserApprovedNasheed = false
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted; SAF tracks will still function seamlessly
        } catch (_: Exception) {
        }

        songs
    }

    data class SafScanResult(
        val songs: List<SongEntity>,
        val lyrics: List<LyricsEntity>
    )

    suspend fun scanSafTree(treeUri: Uri, folderDisplayName: String): SafScanResult = withContext(Dispatchers.IO) {
        pruneArtworkCacheIfNeeded()
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext SafScanResult(emptyList(), emptyList())

        val collectedSongs = mutableListOf<SongEntity>()
        val collectedLyrics = mutableListOf<LyricsEntity>()
        val lrcFilesByBaseName = mutableMapOf<String, DocumentFile>()
        val audioDocs = mutableListOf<Pair<DocumentFile, String>>()
        val visitedUris = HashSet<String>()

        fun traverse(dir: DocumentFile, currentFolderName: String) {
            val dirUriStr = dir.uri.toString()
            if (!visitedUris.add(dirUriStr)) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                emptyArray()
            }
            children.forEach { child ->
                if (child.isDirectory) {
                    traverse(child, child.name ?: currentFolderName)
                } else if (child.isFile) {
                    val name = child.name ?: return@forEach
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val mime = child.type.orEmpty()
                    if (ext == "lrc") {
                        lrcFilesByBaseName[name.substringBeforeLast('.').lowercase()] = child
                    } else if (
                        ext in SUPPORTED_EXTENSIONS ||
                        mime.startsWith("audio/") ||
                        mime == "application/ogg" ||
                        mime == "application/x-ogg" ||
                        mime == "application/x-flac"
                    ) {
                        audioDocs.add(child to currentFolderName)
                    }
                }
            }
        }

        traverse(root, folderDisplayName)

        audioDocs.forEach { (doc, subFolderName) ->
            val song = extractSongFromUri(
                uri = doc.uri,
                fallbackName = doc.name,
                fallbackSize = doc.length(),
                folderPath = treeUri.toString(),
                folderName = subFolderName,
                filterMusicTracks = true
            )
            if (song != null) {
                collectedSongs.add(song)
                val baseName = (doc.name ?: song.title).substringBeforeLast('.').lowercase()
                val lrcDoc = lrcFilesByBaseName[baseName]
                if (lrcDoc != null) {
                    val lrcText = readTextFromUri(lrcDoc.uri)
                    if (!lrcText.isNullOrBlank()) {
                        collectedLyrics.add(LyricsEntity(songId = song.id, rawContent = lrcText))
                    }
                }
            }
        }

        SafScanResult(collectedSongs, collectedLyrics)
    }

    data class SafFileImportResult(
        val songs: List<SongEntity>,
        val skippedMusicCount: Int
    )

    suspend fun importSafFiles(uris: List<Uri>): SafFileImportResult = withContext(Dispatchers.IO) {
        pruneArtworkCacheIfNeeded()
        val imported = uris.mapNotNull { uri ->
            extractSongFromUri(
                uri = uri,
                fallbackName = null,
                fallbackSize = 0L,
                folderPath = "saf_imports",
                folderName = "Imported Files",
                filterMusicTracks = true
            )
        }
        val filteredCount = imported.count { it.isFilteredMusic }
        SafFileImportResult(songs = imported, skippedMusicCount = filteredCount)
    }

    fun extractSongFromUri(
        uri: Uri,
        fallbackName: String? = null,
        fallbackSize: Long = 0L,
        folderPath: String = "external",
        folderName: String = "External",
        filterMusicTracks: Boolean = true
    ): SongEntity? {
        val uriString = uri.toString()
        val id = -abs(uriString.hashCode().toLong()).let { if (it == 0L) -1L else it }

        var displayName = fallbackName ?: ""
        var fileSize = fallbackSize
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && displayName.isBlank()) {
                        displayName = c.getString(nameIdx).orEmpty()
                    }
                    if (sizeIdx >= 0 && fileSize <= 0L) {
                        fileSize = c.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (displayName.isBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
        }
        val ext = displayName.substringAfterLast('.', "")
            .ifBlank { uri.lastPathSegment?.substringAfterLast('.', "").orEmpty() }
            .lowercase()
        val resolvedMime = context.contentResolver.getType(uri).orEmpty().ifBlank { guessMimeType(ext) }

        val retriever = MediaMetadataRetriever()
        var title = displayName.substringBeforeLast('.').ifBlank { "Nasheed" }
        var artist = "Unknown Artist"
        var album = "Unknown Album"
        var duration = 0L
        var trackNum: Int? = null
        var genre: String? = null
        var artworkUri: String? = null

        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { duration = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.toIntOrNull()?.let { trackNum = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() }?.let { genre = it }

            val artBytes = retriever.embeddedPicture
            if (artBytes != null && artBytes.isNotEmpty()) {
                val uriHash = uriString.hashCode().toUInt().toString(16)
                val artFile = File(artworkCacheDir, "art_saf_${abs(id)}_${uriHash}.jpg")
                FileOutputStream(artFile).use { it.write(artBytes) }
                if (artFile.exists() && artFile.length() > 0L) {
                    artworkUri = Uri.fromFile(artFile).toString()
                } else {
                    artFile.delete()
                }
            }
        } catch (_: Exception) {
            // Still allow ExoPlayer to attempt playback even if MediaMetadataRetriever can't read exotic container tags
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val isFilteredMusicTrack = filterMusicTracks && AudioContentFilter.isExcludedMusicTrack(
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            displayName = displayName,
            folderPath = folderPath
        )

        return SongEntity(
            id = id,
            title = title,
            artist = artist,
            album = album,
            duration = duration,
            uri = uriString,
            mimeType = resolvedMime,
            formatLabel = resolveFormatLabel(ext, resolvedMime),
            artworkUri = artworkUri,
            fileSize = fileSize,
            dateAdded = System.currentTimeMillis(),
            trackNumber = trackNum,
            genre = genre,
            folderPath = folderPath,
            folderName = folderName,
            isSafTrack = true,
            isFilteredMusic = isFilteredMusicTrack,
            isUserApprovedNasheed = false
        )
    }

    fun readTextFromUri(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts embedded cover artwork for MediaStore tracks lazily in the background
     * AFTER the track list is already visible to the user, yielding between tracks so UI & playback never stall.
     */
    suspend fun extractMissingArtworkForBatch(
        candidates: List<Pair<Long, String>>,
        onBatchReady: suspend (List<Pair<Long, String>>) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (candidates.isEmpty()) return@withContext
        val existingFiles = runCatching { artworkCacheDir.list()?.toHashSet().orEmpty() }.getOrDefault(emptySet())
        val pendingUpdates = ArrayList<Pair<Long, String>>(8)
        var extractedCount = 0

        for ((id, uriStr) in candidates) {
            currentCoroutineContext().ensureActive()
            val artName = "art_ms_${id}.jpg"
            val noArtName = "noart_ms_${id}.flag"
            if (artName in existingFiles) {
                val artFile = File(artworkCacheDir, artName)
                if (artFile.length() > 0L) {
                    pendingUpdates.add(id to Uri.fromFile(artFile).toString())
                }
                continue
            }
            if (noArtName in existingFiles) continue

            val resolved = resolveMediaStoreEmbeddedArtwork(Uri.parse(uriStr), id)
            if (resolved != null) {
                pendingUpdates.add(id to resolved)
            }
            extractedCount++
            if (pendingUpdates.size >= 20) {
                onBatchReady(pendingUpdates.toList())
                pendingUpdates.clear()
            }
            // Yield gently so foreground UI, Room reads, and audio decoding stay completely smooth
            if (extractedCount % 3 == 0) {
                delay(45L)
            } else {
                yield()
            }
        }
        if (pendingUpdates.isNotEmpty()) {
            onBatchReady(pendingUpdates.toList())
        }
        pruneArtworkCacheIfNeeded()
    }

    private fun resolveMediaStoreEmbeddedArtwork(contentUri: Uri, id: Long): String? {
        val artFile = File(artworkCacheDir, "art_ms_${id}.jpg")
        if (artFile.exists() && artFile.length() > 0L) {
            return Uri.fromFile(artFile).toString()
        }
        val noArtFlag = File(artworkCacheDir, "noart_ms_${id}.flag")
        if (noArtFlag.exists()) {
            return null
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            val artBytes = retriever.embeddedPicture
            if (artBytes != null && artBytes.isNotEmpty()) {
                FileOutputStream(artFile).use { it.write(artBytes) }
                if (artFile.exists() && artFile.length() > 0L) {
                    Uri.fromFile(artFile).toString()
                } else {
                    artFile.delete()
                    null
                }
            } else {
                runCatching { FileOutputStream(noArtFlag).use { it.write(1) } }
                null
            }
        } catch (_: Exception) {
            runCatching { FileOutputStream(noArtFlag).use { it.write(1) } }
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveFormatLabel(ext: String, mime: String): String {
        val cleanExt = ext.uppercase()
        if (cleanExt in setOf(
                "MP3", "OPUS", "AAC", "M4A", "M4B", "M4R", "FLAC", "WAV", "OGG", "OGA",
                "WEBM", "AMR", "3GP", "3GPP", "MID", "MIDI", "WMA", "AIFF", "AIF",
                "ALAC", "APE", "WV", "MKA", "SPX", "MP2", "MPGA", "CAF", "AC3", "EAC3"
            )
        ) {
            return when (cleanExt) {
                "OGA" -> "OGG"
                "AIF" -> "AIFF"
                "MID" -> "MIDI"
                "3GPP" -> "3GP"
                "MPGA" -> "MP3"
                else -> cleanExt
            }
        }
        return when {
            mime.contains("mpeg", true) || mime.contains("mp3", true) -> "MP3"
            mime.contains("opus", true) -> "OPUS"
            mime.contains("flac", true) -> "FLAC"
            mime.contains("alac", true) -> "ALAC"
            mime.contains("mp4", true) || mime.contains("m4a", true) -> "M4A"
            mime.contains("aac", true) -> "AAC"
            mime.contains("wav", true) || mime.contains("wave", true) -> "WAV"
            mime.contains("ogg", true) || mime.contains("vorbis", true) -> "OGG"
            mime.contains("wma", true) || mime.contains("ms-wma", true) -> "WMA"
            mime.contains("aiff", true) -> "AIFF"
            mime.contains("amr", true) -> "AMR"
            mime.contains("webm", true) -> "WEBM"
            mime.contains("midi", true) -> "MIDI"
            mime.contains("matroska", true) -> "MKA"
            mime.contains("ac3", true) -> "AC3"
            else -> "AUDIO"
        }
    }

    private fun guessMimeType(ext: String): String = when (ext) {
        "mp3", "mpga" -> "audio/mpeg"
        "mp2" -> "audio/mp2"
        "opus" -> "audio/opus"
        "aac" -> "audio/aac"
        "m4a", "m4b", "m4r" -> "audio/mp4"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg", "oga", "spx" -> "audio/ogg"
        "webm" -> "audio/webm"
        "3gp", "3gpp" -> "audio/3gpp"
        "amr" -> "audio/amr"
        "mid", "midi" -> "audio/midi"
        "wma" -> "audio/x-ms-wma"
        "aiff", "aif" -> "audio/aiff"
        "mka" -> "audio/x-matroska"
        "ac3" -> "audio/ac3"
        "eac3" -> "audio/eac3"
        else -> "audio/*"
    }
}
