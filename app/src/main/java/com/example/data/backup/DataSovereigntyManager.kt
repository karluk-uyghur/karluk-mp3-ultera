package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.core.security.KarlukCryptoVault
import com.example.data.database.FavoriteEntity
import com.example.data.database.KarlukDatabase
import com.example.data.database.PlaylistEntity
import com.example.data.database.PlaylistSongCrossRef
import com.example.data.database.SearchHistoryEntity
import com.example.data.datastore.UserPreferencesRepository
import com.example.domain.model.AccentOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.SortOption
import com.example.domain.model.TextColorOption
import com.example.domain.model.ThemeAtmosphere
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DataImportSummary(
    val restoredSettings: Boolean,
    val restoredBookmarksCount: Int,
    val restoredPlaylistsCount: Int,
    val restoredFavoritesCount: Int,
    val restoredSearchQueriesCount: Int
)

/**
 * Data Sovereignty engine for Karluk MP3 Pro:
 * - Open-format portable export & restore in JSON, Markdown, and raw SQLite (.db)
 * - AES-256-GCM local encryption-at-rest snapshot sync via [KarlukCryptoVault]
 * - Clean-uninstall shred & wipe preserving external user audio files
 */
class DataSovereigntyManager(
    private val context: Context,
    private val database: KarlukDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    val cryptoVault: KarlukCryptoVault
) {

    private val appContext = context.applicationContext
    private val dao = database.karlukDao()

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val settings = preferencesRepository.userSettingsFlow.first()
        val bookmarks = preferencesRepository.bookmarkedChaptersFlow.first()
        val lastRead = preferencesRepository.lastReadChapterIdFlow.first()
        val allSongs = dao.getAllSongsOnce()
        val songById = allSongs.associateBy { it.id }
        val favorites = dao.observeFavorites().first()
        val playlists = dao.observePlaylistsWithSongs().first()
        val searchHistory = dao.observeSearchHistory().first()

        val root = JSONObject()
        root.put("schema", "karluk_mp3_pro_sovereignty_v1")
        root.put("appVersion", BuildConfig.VERSION_NAME)
        root.put("exportedAtEpochMs", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("language", settings.language.code)
            put("themeAtmosphere", settings.themeAtmosphere.id)
            put("accentOption", settings.accentOption.id)
            put("textColorOption", settings.textColorOption.id)
            put("customTextColorArgb", settings.customTextColorArgb)
            put("fontScale", settings.fontScale.toDouble())
            put("glassOpacity", settings.glassOpacity.toDouble())
            put("reducedMotion", settings.reducedMotion)
            put("lowPowerMode", settings.lowPowerMode)
            put("resumePlaybackOnLaunch", settings.resumePlaybackOnLaunch)
            put("gaplessPlayback", settings.gaplessPlayback)
            put("autoScanOnStartup", settings.autoScanOnStartup)
            put("shuffleEnabled", settings.shuffleEnabled)
            put("repeatMode", settings.repeatMode.name)
            put("librarySortOption", settings.librarySortOption.name)
        }
        root.put("settings", settingsObj)

        val qutadghuObj = JSONObject().apply {
            put("lastReadChapterId", lastRead ?: JSONObject.NULL)
            put("bookmarkedChapters", JSONArray(bookmarks.sorted()))
        }
        root.put("qutadghuBilik", qutadghuObj)

        val favUris = JSONArray()
        favorites.forEach { fav ->
            val song = songById[fav.songId]
            if (song != null) {
                favUris.put(
                    JSONObject().apply {
                        put("uri", song.uri)
                        put("title", song.title)
                        put("addedAt", fav.addedAt)
                    }
                )
            }
        }
        root.put("favorites", favUris)

        val playlistsArr = JSONArray()
        playlists.forEach { pws ->
            val pObj = JSONObject().apply {
                put("name", pws.playlist.name)
                put("createdAt", pws.playlist.createdAt)
                val uris = JSONArray()
                pws.songs.forEach { s -> uris.put(s.uri) }
                put("songUris", uris)
            }
            playlistsArr.put(pObj)
        }
        root.put("playlists", playlistsArr)

        val searchArr = JSONArray()
        searchHistory.forEach { item ->
            searchArr.put(
                JSONObject().apply {
                    put("query", item.query)
                    put("searchedAt", item.searchedAt)
                }
            )
        }
        root.put("searchHistory", searchArr)

        val approvedArr = JSONArray()
        allSongs.filter { it.isUserApprovedNasheed }.forEach { approvedArr.put(it.uri) }
        root.put("approvedNasheedUris", approvedArr)

        root.toString(2)
    }

    suspend fun exportToMarkdown(): String = withContext(Dispatchers.IO) {
        val settings = preferencesRepository.userSettingsFlow.first()
        val bookmarks = preferencesRepository.bookmarkedChaptersFlow.first()
        val lastRead = preferencesRepository.lastReadChapterIdFlow.first()
        val allSongs = dao.getAllSongsOnce()
        val songById = allSongs.associateBy { it.id }
        val favorites = dao.observeFavorites().first()
        val playlists = dao.observePlaylistsWithSongs().first()
        val searchHistory = dao.observeSearchHistory().first()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        buildString {
            appendLine("# Karluk MP3 Pro — Portable Data Backup")
            appendLine()
            appendLine("- **App Version**: ${BuildConfig.VERSION_NAME}")
            appendLine("- **Exported At**: $timestamp")
            appendLine("- **Encryption at Rest**: AES-256-GCM (${if (cryptoVault.isHardwareKeystoreAvailable) "Android Keystore" else "Local Private Vault"})")
            appendLine()
            appendLine("## Preferences")
            appendLine("- Language: `${settings.language.code}` (${settings.language.nativeName})")
            appendLine("- Theme Atmosphere: `${settings.themeAtmosphere.id}`")
            appendLine("- Accent Color: `${settings.accentOption.id}`")
            appendLine("- Text Color Option: `${settings.textColorOption.id}`")
            appendLine("- Font Scale: `${"%.2f".format(Locale.US, settings.fontScale)}`")
            appendLine("- Glass Opacity: `${"%.2f".format(Locale.US, settings.glassOpacity)}`")
            appendLine("- Library Sort: `${settings.librarySortOption.name}`")
            appendLine()
            appendLine("## Qutadghu Bilik Saved Notes")
            val lastSectionTitle = lastRead ?: "None"
            appendLine("- Last Read ID: $lastSectionTitle")
            if (bookmarks.isEmpty()) {
                appendLine("- Bookmarked IDs: None")
            } else {
                appendLine("- Bookmarked IDs (${bookmarks.size}):")
                bookmarks.sorted().forEach { id ->
                    appendLine("  - `$id`")
                }
            }
            appendLine()
            appendLine("## Favorite Nasheeds (${favorites.size})")
            if (favorites.isEmpty()) {
                appendLine("- None")
            } else {
                favorites.forEach { fav ->
                    val song = songById[fav.songId]
                    if (song != null) {
                        appendLine("- **${song.title}** — ${song.artist} (`${song.formatLabel}`)")
                    }
                }
            }
            appendLine()
            appendLine("## Playlists (${playlists.size})")
            if (playlists.isEmpty()) {
                appendLine("- None")
            } else {
                playlists.forEach { pws ->
                    appendLine("### ${pws.playlist.name} (${pws.songs.size})")
                    pws.songs.forEach { song ->
                        appendLine("- ${song.title} — ${song.artist}")
                    }
                }
            }
            appendLine()
            appendLine("## Search History (${searchHistory.size})")
            if (searchHistory.isEmpty()) {
                appendLine("- None")
            } else {
                searchHistory.forEach { entry ->
                    appendLine("- ${entry.query}")
                }
            }
        }
    }

    suspend fun exportJsonToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = exportToJson()
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output stream for JSON export")
            syncEncryptedVaultSnapshot()
            Unit
        }
    }

    suspend fun exportMarkdownToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = exportToMarkdown()
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output stream for Markdown export")
        }
    }

    suspend fun exportSqliteToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            // Checkpoint WAL so the exported .db file is completely self-contained
            runCatching {
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
            }
            val dbFile = appContext.getDatabasePath(DB_NAME)
            require(dbFile.exists() && dbFile.length() > 0L) { "Database file not found" }
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(dbFile).use { input ->
                    input.copyTo(out)
                }
                out.flush()
            } ?: error("Cannot open output stream for SQLite export")
        }
    }

    suspend fun importFromJson(rawJson: String): Result<DataImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(rawJson.toByteArray(Charsets.UTF_8).size <= MAX_JSON_IMPORT_BYTES) {
                "Backup JSON exceeds maximum allowed size"
            }
            val root = JSONObject(rawJson)
            val schema = root.optString("schema", "")
            require(schema.startsWith("karluk_mp3_pro")) {
                "Unsupported backup JSON schema"
            }

            var restoredSettings = false
            root.optJSONObject("settings")?.let { s ->
                s.optString("language").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setLanguage(AppLanguage.fromCode(it))
                }
                s.optString("themeAtmosphere").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setThemeAtmosphere(ThemeAtmosphere.fromId(it))
                }
                s.optString("accentOption").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setAccentOption(AccentOption.fromId(it))
                }
                s.optString("textColorOption").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setTextColorOption(TextColorOption.fromId(it))
                }
                val customColor = s.optLong("customTextColorArgb", 0L)
                if (customColor != 0L) {
                    preferencesRepository.setCustomTextColorArgb(customColor)
                }
                if (s.has("fontScale")) {
                    preferencesRepository.setFontScale(s.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.40f))
                }
                if (s.has("glassOpacity")) {
                    preferencesRepository.setGlassOpacity(s.optDouble("glassOpacity", 0.14).toFloat().coerceIn(0.00f, 0.85f))
                }
                if (s.has("reducedMotion")) {
                    preferencesRepository.setReducedMotion(s.optBoolean("reducedMotion", false))
                }
                if (s.has("lowPowerMode")) {
                    preferencesRepository.setLowPowerMode(s.optBoolean("lowPowerMode", false))
                }
                if (s.has("resumePlaybackOnLaunch")) {
                    preferencesRepository.setResumePlayback(s.optBoolean("resumePlaybackOnLaunch", true))
                }
                if (s.has("gaplessPlayback")) {
                    preferencesRepository.setGaplessPlayback(s.optBoolean("gaplessPlayback", true))
                }
                if (s.has("autoScanOnStartup")) {
                    preferencesRepository.setAutoScanOnStartup(s.optBoolean("autoScanOnStartup", true))
                }
                if (s.has("shuffleEnabled")) {
                    preferencesRepository.setShuffleEnabled(s.optBoolean("shuffleEnabled", false))
                }
                s.optString("repeatMode").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setRepeatMode(RepeatModeOption.fromName(it))
                }
                s.optString("librarySortOption").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setLibrarySortOption(SortOption.fromName(it))
                }
                restoredSettings = true
            }

            var bookmarksCount = 0
            root.optJSONObject("qutadghuBilik")?.let { qb ->
                val lastRead = qb.optString("lastReadChapterId", "").takeIf { it.isNotBlank() && it != "null" }
                if (lastRead != null) {
                    preferencesRepository.setLastReadChapterId(lastRead)
                }
                val arr = qb.optJSONArray("bookmarkedChapters")
                val existing = preferencesRepository.getBookmarkedChaptersSync()
                if (arr != null) {
                    for (i in 0 until arr.length().coerceAtMost(200)) {
                        val sectionId = arr.optString(i).trim()
                        if (sectionId.isNotBlank() && sectionId !in existing) {
                            preferencesRepository.toggleBookmarkedChapter(sectionId)
                            bookmarksCount++
                        } else if (sectionId.isNotBlank()) {
                            bookmarksCount++
                        }
                    }
                }
            }

            val allSongs = dao.getAllSongsOnce()
            val songByUri = allSongs.associateBy { it.uri }

            var favoritesCount = 0
            root.optJSONArray("favorites")?.let { favArr ->
                for (i in 0 until favArr.length().coerceAtMost(5000)) {
                    val obj = favArr.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri")
                    val match = songByUri[uri] ?: continue
                    dao.insertFavorite(
                        FavoriteEntity(
                            songId = match.id,
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                    favoritesCount++
                }
            }

            var playlistsCount = 0
            root.optJSONArray("playlists")?.let { pArr ->
                for (i in 0 until pArr.length().coerceAtMost(200)) {
                    val obj = pArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim().take(120)
                    if (name.isBlank()) continue
                    val playlistId = dao.insertPlaylist(
                        PlaylistEntity(
                            name = name,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    val uris = obj.optJSONArray("songUris")
                    if (uris != null) {
                        for (j in 0 until uris.length().coerceAtMost(2000)) {
                            val song = songByUri[uris.optString(j)] ?: continue
                            dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = song.id))
                        }
                    }
                    playlistsCount++
                }
            }

            var searchCount = 0
            root.optJSONArray("searchHistory")?.let { sArr ->
                for (i in 0 until sArr.length().coerceAtMost(100)) {
                    val obj = sArr.optJSONObject(i) ?: continue
                    val query = obj.optString("query").trim().take(120)
                    if (query.isBlank()) continue
                    dao.upsertSearchHistory(
                        SearchHistoryEntity(
                            query = query,
                            searchedAt = obj.optLong("searchedAt", System.currentTimeMillis())
                        )
                    )
                    searchCount++
                }
            }

            root.optJSONArray("approvedNasheedUris")?.let { aArr ->
                val idsToApprove = mutableListOf<Long>()
                for (i in 0 until aArr.length().coerceAtMost(5000)) {
                    val song = songByUri[aArr.optString(i)] ?: continue
                    idsToApprove.add(song.id)
                }
                if (idsToApprove.isNotEmpty()) {
                    dao.approveFilteredSongsAsNasheedBatch(idsToApprove)
                }
            }

            syncEncryptedVaultSnapshot()

            DataImportSummary(
                restoredSettings = restoredSettings,
                restoredBookmarksCount = bookmarksCount,
                restoredPlaylistsCount = playlistsCount,
                restoredFavoritesCount = favoritesCount,
                restoredSearchQueriesCount = searchCount
            )
        }
    }

    suspend fun importJsonFromUri(uri: Uri): Result<DataImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readBoundedBytes(uri, MAX_JSON_IMPORT_BYTES)
            importFromJson(bytes.toString(Charsets.UTF_8)).getOrThrow()
        }
    }

    suspend fun importSqliteFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readBoundedBytes(uri, MAX_SQLITE_IMPORT_BYTES)
            require(isValidSqliteHeader(bytes)) {
                "Invalid SQLite database header"
            }
            val dbFile = appContext.getDatabasePath(DB_NAME)
            val parent = dbFile.parentFile ?: error("Database directory missing")
            if (!parent.exists()) parent.mkdirs()

            val staged = File(parent, "$DB_NAME.import.tmp")
            FileOutputStream(staged).use { it.write(bytes) }

            // Flush & close current WAL files cleanly before replacing DB
            runCatching {
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").close()
            }
            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                runCatching { File(dbFile.path + suffix).delete() }
            }
            if (!staged.renameTo(dbFile)) {
                FileInputStream(staged).use { input ->
                    FileOutputStream(dbFile).use { output -> input.copyTo(output) }
                }
                staged.delete()
            }
            syncEncryptedVaultSnapshot()
            Unit
        }
    }

    /**
     * Encrypts sensitive local application state at rest into AES-256-GCM storage.
     */
    suspend fun syncEncryptedVaultSnapshot(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = exportToJson().toByteArray(Charsets.UTF_8)
            cryptoVault.writeEncrypted(KarlukCryptoVault.DEFAULT_STATE_FILE, snapshot)
        }.getOrDefault(false)
    }

    /**
     * Securely shreds the AES-256-GCM encrypted vault and clears all personal app history,
     * search logs, cached artwork, and book progress while keeping external user audio files safe.
     */
    suspend fun cleanUninstallWipe(): Boolean = withContext(Dispatchers.IO) {
        val shredded = cryptoVault.secureShredAll()
        runCatching {
            dao.clearHistory()
            dao.clearSearchHistory()
            dao.clearAllTrash()
        }
        preferencesRepository.clearCachedPreferencesAndBookProgress()
        shredded
    }

    private fun readBoundedBytes(uri: Uri, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                require(total <= maxBytes) { "Imported file exceeds maximum allowed size" }
                out.write(buf, 0, read)
            }
        } ?: error("Unable to open selected file")
        return out.toByteArray()
    }

    companion object {
        private const val DB_NAME = "karluk_mp3_pro.db"
        private const val MAX_JSON_IMPORT_BYTES = 5 * 1024 * 1024 // 5 MB
        private const val MAX_SQLITE_IMPORT_BYTES = 50 * 1024 * 1024 // 50 MB
        private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

        fun isValidSqliteHeader(bytes: ByteArray): Boolean {
            if (bytes.size < SQLITE_MAGIC.size) return false
            for (i in SQLITE_MAGIC.indices) {
                if (bytes[i] != SQLITE_MAGIC[i]) return false
            }
            return true
        }
    }
}
