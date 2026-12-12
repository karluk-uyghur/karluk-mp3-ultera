package com.example.data.datastore

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.SortOption
import com.example.domain.model.TextColorOption
import com.example.domain.model.ThemeAtmosphere
import com.example.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "karluk_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

data class SavedEqualizerPrefs(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val bandLevels: List<Short> = emptyList(),
    val bassBoostEnabled: Boolean = false,
    val bassBoostStrength: Int = 0,
    val virtualizerEnabled: Boolean = false,
    val virtualizerStrength: Int = 0,
    val loudnessEnabled: Boolean = false,
    val loudnessGainMb: Int = 0,
    val balance: Float = 0f
)

class UserPreferencesRepository(private val context: Context) {

    private val localeMirrorPrefs by lazy {
        context.getSharedPreferences("karluk_locale_mirror", Context.MODE_PRIVATE)
    }

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_welcome_v3_done")
        val INITIAL_SCAN_DONE = booleanPreferencesKey("initial_scan_done")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_ATMOSPHERE = stringPreferencesKey("theme_atmosphere")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val TEXT_COLOR_OPTION = stringPreferencesKey("text_color_option")
        val CUSTOM_TEXT_COLOR_ARGB = longPreferencesKey("custom_text_color_argb")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
        val CUSTOM_BACKGROUND_URI = stringPreferencesKey("custom_background_uri")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val LIBRARY_SORT_OPTION = stringPreferencesKey("library_sort_option")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_ENABLED = booleanPreferencesKey("bass_enabled")
        val BASS_STRENGTH = intPreferencesKey("bass_strength")
        val VIRT_ENABLED = booleanPreferencesKey("virt_enabled")
        val VIRT_STRENGTH = intPreferencesKey("virt_strength")
        val LOUD_ENABLED = booleanPreferencesKey("loud_enabled")
        val LOUD_GAIN = intPreferencesKey("loud_gain")
        val BALANCE = floatPreferencesKey("balance")
    }

    private fun safeMirrorString(key: String, default: String? = null): String? =
        runCatching { localeMirrorPrefs.getString(key, default) }.getOrDefault(default)

    private fun safeMirrorBool(key: String, default: Boolean): Boolean =
        runCatching { localeMirrorPrefs.getBoolean(key, default) }.getOrDefault(default)

    private fun safeMirrorLong(key: String, default: Long): Long =
        runCatching { localeMirrorPrefs.getLong(key, default) }.getOrDefault(default)

    private fun safeMirrorFloat(key: String, default: Float): Float =
        runCatching { localeMirrorPrefs.getFloat(key, default) }.getOrDefault(default)

    private fun safeMirrorInt(key: String, default: Int): Int =
        runCatching { localeMirrorPrefs.getInt(key, default) }.getOrDefault(default)

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val onboardingDone = prefs[Keys.ONBOARDING_DONE]
                ?: safeMirrorBool("onboarding_welcome_v3_done", false)
            val dsSongId = prefs[Keys.LAST_SONG_ID] ?: -1L
            val mirrorSongId = safeMirrorLong("last_song_id", -1L)
            val resolvedSongId = if (dsSongId != -1L) dsSongId else mirrorSongId
            val resolvedPosMs = if (dsSongId != -1L) {
                prefs[Keys.LAST_POSITION_MS] ?: safeMirrorLong("last_position_ms", 0L)
            } else {
                safeMirrorLong("last_position_ms", 0L)
            }
            UserSettings(
                onboardingCompleted = onboardingDone,
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: getSavedLanguageSync().code),
                themeAtmosphere = ThemeAtmosphere.fromId(
                    prefs[Keys.THEME_ATMOSPHERE]
                        ?: safeMirrorString("theme_atmosphere", ThemeAtmosphere.DEEP_NAVY.id)
                        ?: ThemeAtmosphere.DEEP_NAVY.id
                ),
                accentOption = AccentOption.fromId(
                    prefs[Keys.ACCENT_OPTION]
                        ?: safeMirrorString("accent_option", AccentOption.CYAN.id)
                        ?: AccentOption.CYAN.id
                ),
                textColorOption = TextColorOption.fromId(
                    prefs[Keys.TEXT_COLOR_OPTION]
                        ?: safeMirrorString("text_color_option", TextColorOption.AUTO.id)
                        ?: TextColorOption.AUTO.id
                ),
                customTextColorArgb = prefs[Keys.CUSTOM_TEXT_COLOR_ARGB]
                    ?: safeMirrorLong("custom_text_color_argb", 0L),
                fontScale = (prefs[Keys.FONT_SCALE] ?: safeMirrorFloat("font_scale", 1.0f)).coerceIn(0.85f, 1.40f),
                glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: safeMirrorFloat("glass_opacity", 0.14f)).coerceIn(0.00f, 0.85f),
                reducedMotion = prefs[Keys.REDUCED_MOTION]
                    ?: safeMirrorBool("reduced_motion", false),
                lowPowerMode = prefs[Keys.LOW_POWER_MODE]
                    ?: safeMirrorBool("low_power_mode", false),
                resumePlaybackOnLaunch = prefs[Keys.RESUME_PLAYBACK]
                    ?: safeMirrorBool("resume_playback", true),
                gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK]
                    ?: safeMirrorBool("gapless_playback", true),
                autoScanOnStartup = prefs[Keys.AUTO_SCAN]
                    ?: safeMirrorBool("auto_scan", true),
                lastSongId = resolvedSongId,
                lastPositionMs = resolvedPosMs.coerceAtLeast(0L),
                customBackgroundUri = prefs[Keys.CUSTOM_BACKGROUND_URI]?.takeIf { it.isNotBlank() }
                    ?: safeMirrorString("custom_background_uri", null)?.takeIf { it.isNotBlank() },
                shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED]
                    ?: safeMirrorBool("shuffle_enabled", false),
                repeatMode = RepeatModeOption.fromName(
                    prefs[Keys.REPEAT_MODE]
                        ?: safeMirrorString("repeat_mode", RepeatModeOption.OFF.name)
                        ?: RepeatModeOption.OFF.name
                ),
                librarySortOption = SortOption.fromName(
                    prefs[Keys.LIBRARY_SORT_OPTION]
                        ?: safeMirrorString("library_sort_option", SortOption.TITLE.name)
                        ?: SortOption.TITLE.name
                )
            )
        }
        .distinctUntilChanged()
        .catch { emit(getInitialSettingsSync()) }

    val equalizerPrefsFlow: Flow<SavedEqualizerPrefs> = context.dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val rawBands = prefs[Keys.EQ_BANDS] ?: safeMirrorString("eq_bands", "").orEmpty()
            val parsedBands = if (rawBands.isBlank()) {
                emptyList()
            } else {
                rawBands.split(",").mapNotNull { it.trim().toShortOrNull() }
            }
            val presetId = prefs[Keys.EQ_PRESET]
                ?: safeMirrorString("eq_preset", EqualizerPreset.FLAT.id)
                ?: EqualizerPreset.FLAT.id
            SavedEqualizerPrefs(
                enabled = prefs[Keys.EQ_ENABLED] ?: safeMirrorBool("eq_enabled", false),
                preset = EqualizerPreset.entries.firstOrNull { it.id == presetId } ?: EqualizerPreset.FLAT,
                bandLevels = parsedBands,
                bassBoostEnabled = prefs[Keys.BASS_ENABLED] ?: safeMirrorBool("bass_enabled", false),
                bassBoostStrength = prefs[Keys.BASS_STRENGTH] ?: safeMirrorInt("bass_strength", 0),
                virtualizerEnabled = prefs[Keys.VIRT_ENABLED] ?: safeMirrorBool("virt_enabled", false),
                virtualizerStrength = prefs[Keys.VIRT_STRENGTH] ?: safeMirrorInt("virt_strength", 0),
                loudnessEnabled = prefs[Keys.LOUD_ENABLED] ?: safeMirrorBool("loud_enabled", false),
                loudnessGainMb = prefs[Keys.LOUD_GAIN] ?: safeMirrorInt("loud_gain", 0),
                balance = prefs[Keys.BALANCE] ?: safeMirrorFloat("balance", 0f)
            )
        }
        .distinctUntilChanged()
        .catch { emit(SavedEqualizerPrefs()) }

    fun getSavedLanguageSync(): AppLanguage {
        val code = safeMirrorString("lang_code", AppLanguage.UYGHUR.code) ?: AppLanguage.UYGHUR.code
        return AppLanguage.fromCode(code)
    }

    fun getOnboardingCompletedSync(): Boolean = safeMirrorBool("onboarding_welcome_v3_done", false)

    fun hasCompletedInitialScanSync(): Boolean = safeMirrorBool("initial_scan_done", false)

    fun getAutoScanOnStartupSync(): Boolean = safeMirrorBool("auto_scan", true)

    fun getShuffleEnabledSync(): Boolean = safeMirrorBool("shuffle_enabled", false)

    fun getRepeatModeSync(): RepeatModeOption {
        val raw = safeMirrorString("repeat_mode", RepeatModeOption.OFF.name) ?: RepeatModeOption.OFF.name
        return RepeatModeOption.fromName(raw)
    }

    fun getPlaybackSpeedSync(): Float =
        safeMirrorFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)

    fun getLibrarySortOptionSync(): SortOption {
        val raw = safeMirrorString("library_sort_option", SortOption.TITLE.name) ?: SortOption.TITLE.name
        return SortOption.fromName(raw)
    }

    fun getTextColorOptionSync(): TextColorOption {
        val raw = safeMirrorString("text_color_option", TextColorOption.AUTO.id) ?: TextColorOption.AUTO.id
        return TextColorOption.fromId(raw)
    }

    fun getCustomTextColorArgbSync(): Long = safeMirrorLong("custom_text_color_argb", 0L)

    fun getLastSongIdSync(): Long = safeMirrorLong("last_song_id", -1L)

    fun getLastPositionMsSync(): Long = safeMirrorLong("last_position_ms", 0L).coerceAtLeast(0L)

    fun getLastQueueIdsSync(): List<Long> {
        val raw = safeMirrorString("last_queue_ids", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }.take(400)
    }

    fun getResumePlaybackSync(): Boolean = safeMirrorBool("resume_playback", true)

    fun getInitialSettingsSync(): UserSettings {
        return runCatching {
            UserSettings(
                onboardingCompleted = getOnboardingCompletedSync(),
                language = getSavedLanguageSync(),
                themeAtmosphere = ThemeAtmosphere.fromId(
                    safeMirrorString("theme_atmosphere", ThemeAtmosphere.DEEP_NAVY.id)
                        ?: ThemeAtmosphere.DEEP_NAVY.id
                ),
                accentOption = AccentOption.fromId(
                    safeMirrorString("accent_option", AccentOption.CYAN.id) ?: AccentOption.CYAN.id
                ),
                textColorOption = getTextColorOptionSync(),
                customTextColorArgb = getCustomTextColorArgbSync(),
                fontScale = safeMirrorFloat("font_scale", 1.0f).coerceIn(0.85f, 1.40f),
                glassOpacity = safeMirrorFloat("glass_opacity", 0.14f).coerceIn(0.00f, 0.85f),
                reducedMotion = safeMirrorBool("reduced_motion", false),
                lowPowerMode = safeMirrorBool("low_power_mode", false),
                resumePlaybackOnLaunch = getResumePlaybackSync(),
                gaplessPlayback = safeMirrorBool("gapless_playback", true),
                autoScanOnStartup = getAutoScanOnStartupSync(),
                lastSongId = getLastSongIdSync(),
                lastPositionMs = getLastPositionMsSync(),
                customBackgroundUri = safeMirrorString("custom_background_uri", null)?.takeIf { it.isNotBlank() },
                shuffleEnabled = getShuffleEnabledSync(),
                repeatMode = getRepeatModeSync(),
                librarySortOption = getLibrarySortOptionSync()
            )
        }.getOrElse { UserSettings() }
    }

    /**
     * Persists both SharedPreferences mirror and DataStore inside NonCancellable + IO
     * so UI thread is never blocked and rapid app closure never drops user settings.
     */
    private suspend fun persistSetting(
        mirrorEdit: (android.content.SharedPreferences.Editor) -> Unit,
        dataStoreEdit: (MutablePreferences) -> Unit
    ) {
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching {
                localeMirrorPrefs.edit().apply(mirrorEdit).commit()
            }
            runCatching {
                context.dataStore.edit { dataStoreEdit(it) }
            }
        }
    }

    private suspend fun safeEdit(transform: (MutablePreferences) -> Unit) {
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching {
                context.dataStore.edit { transform(it) }
            }
        }
    }

    fun setOnboardingCompletedSync(completed: Boolean) {
        runCatching { localeMirrorPrefs.edit().putBoolean("onboarding_welcome_v3_done", completed).apply() }
    }

    fun setInitialScanCompletedSync(completed: Boolean) {
        runCatching { localeMirrorPrefs.edit().putBoolean("initial_scan_done", completed).apply() }
    }

    suspend fun setInitialScanCompleted(completed: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("initial_scan_done", completed) },
            dataStoreEdit = { it[Keys.INITIAL_SCAN_DONE] = completed }
        )
    }

    fun setLanguageSync(language: AppLanguage) {
        runCatching { localeMirrorPrefs.edit().putString("lang_code", language.code).apply() }
    }

    suspend fun setLanguage(language: AppLanguage) {
        persistSetting(
            mirrorEdit = { it.putString("lang_code", language.code) },
            dataStoreEdit = { it[Keys.LANGUAGE] = language.code }
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("onboarding_welcome_v3_done", completed) },
            dataStoreEdit = { it[Keys.ONBOARDING_DONE] = completed }
        )
    }

    suspend fun setThemeAtmosphere(atmosphere: ThemeAtmosphere) {
        persistSetting(
            mirrorEdit = { it.putString("theme_atmosphere", atmosphere.id) },
            dataStoreEdit = { it[Keys.THEME_ATMOSPHERE] = atmosphere.id }
        )
    }

    suspend fun setAccentOption(accent: AccentOption) {
        persistSetting(
            mirrorEdit = { it.putString("accent_option", accent.id) },
            dataStoreEdit = { it[Keys.ACCENT_OPTION] = accent.id }
        )
    }

    suspend fun setTextColorOption(option: TextColorOption) {
        persistSetting(
            mirrorEdit = {
                it.putString("text_color_option", option.id)
                it.putLong("custom_text_color_argb", 0L)
            },
            dataStoreEdit = {
                it[Keys.TEXT_COLOR_OPTION] = option.id
                it[Keys.CUSTOM_TEXT_COLOR_ARGB] = 0L
            }
        )
    }

    suspend fun setCustomTextColorArgb(argb: Long) {
        persistSetting(
            mirrorEdit = { it.putLong("custom_text_color_argb", argb) },
            dataStoreEdit = { it[Keys.CUSTOM_TEXT_COLOR_ARGB] = argb }
        )
    }

    suspend fun setFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.40f)
        persistSetting(
            mirrorEdit = { it.putFloat("font_scale", clamped) },
            dataStoreEdit = { it[Keys.FONT_SCALE] = clamped }
        )
    }

    suspend fun setGlassOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.00f, 0.85f)
        persistSetting(
            mirrorEdit = { it.putFloat("glass_opacity", clamped) },
            dataStoreEdit = { it[Keys.GLASS_OPACITY] = clamped }
        )
    }

    suspend fun setReducedMotion(reduced: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("reduced_motion", reduced) },
            dataStoreEdit = { it[Keys.REDUCED_MOTION] = reduced }
        )
    }

    suspend fun setLowPowerMode(lowPower: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("low_power_mode", lowPower) },
            dataStoreEdit = { it[Keys.LOW_POWER_MODE] = lowPower }
        )
    }

    suspend fun setResumePlayback(resume: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("resume_playback", resume) },
            dataStoreEdit = { it[Keys.RESUME_PLAYBACK] = resume }
        )
    }

    suspend fun setGaplessPlayback(gapless: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("gapless_playback", gapless) },
            dataStoreEdit = { it[Keys.GAPLESS_PLAYBACK] = gapless }
        )
    }

    suspend fun setAutoScanOnStartup(autoScan: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("auto_scan", autoScan) },
            dataStoreEdit = { it[Keys.AUTO_SCAN] = autoScan }
        )
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        persistSetting(
            mirrorEdit = { it.putBoolean("shuffle_enabled", enabled) },
            dataStoreEdit = { it[Keys.SHUFFLE_ENABLED] = enabled }
        )
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        persistSetting(
            mirrorEdit = { it.putString("repeat_mode", mode.name) },
            dataStoreEdit = { it[Keys.REPEAT_MODE] = mode.name }
        )
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        persistSetting(
            mirrorEdit = { it.putFloat("playback_speed", clamped) },
            dataStoreEdit = { it[Keys.PLAYBACK_SPEED] = clamped }
        )
    }

    fun setLibrarySortOptionSync(option: SortOption) {
        runCatching { localeMirrorPrefs.edit().putString("library_sort_option", option.name).apply() }
    }

    suspend fun setLibrarySortOption(option: SortOption) {
        persistSetting(
            mirrorEdit = { it.putString("library_sort_option", option.name) },
            dataStoreEdit = { it[Keys.LIBRARY_SORT_OPTION] = option.name }
        )
    }

    suspend fun saveCustomBackgroundFromUri(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        val bgDir = File(context.filesDir, "backgrounds").apply { if (!exists()) mkdirs() }
        val destFile = File(bgDir, "bg_${System.currentTimeMillis()}.jpg")
        val copied = try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } != null
        } catch (_: Exception) {
            false
        }
        if (!copied || !destFile.exists() || destFile.length() <= 0L) {
            destFile.delete()
            return@withContext null
        }
        bgDir.listFiles()?.forEach { file ->
            if (file.absolutePath != destFile.absolutePath) {
                file.delete()
            }
        }
        val savedUri = Uri.fromFile(destFile).toString()
        runCatching { localeMirrorPrefs.edit().putString("custom_background_uri", savedUri).commit() }
        safeEdit { it[Keys.CUSTOM_BACKGROUND_URI] = savedUri }
        savedUri
    }

    suspend fun clearCustomBackground() = withContext(Dispatchers.IO) {
        val bgDir = File(context.filesDir, "backgrounds")
        if (bgDir.exists()) {
            bgDir.listFiles()?.forEach { it.delete() }
        }
        runCatching { localeMirrorPrefs.edit().remove("custom_background_uri").commit() }
        safeEdit { it.remove(Keys.CUSTOM_BACKGROUND_URI) }
    }

    private fun boundedQueueWindow(queueIds: List<Long>, focusSongId: Long): List<Long> {
        if (queueIds.size <= 400) return queueIds
        val focusIdx = queueIds.indexOf(focusSongId).takeIf { it >= 0 } ?: 0
        val half = 200
        val start = (focusIdx - half).coerceIn(0, (queueIds.size - 400).coerceAtLeast(0))
        val end = (start + 400).coerceAtMost(queueIds.size)
        return queueIds.subList(start, end)
    }

    fun saveLastPlaybackSync(
        songId: Long,
        positionMs: Long,
        queueIds: List<Long> = emptyList(),
        commit: Boolean = false
    ) {
        runCatching {
            val safePos = positionMs.coerceAtLeast(0L)
            val editor = localeMirrorPrefs.edit()
                .putLong("last_song_id", songId)
                .putLong("last_position_ms", safePos)
            if (queueIds.isNotEmpty()) {
                editor.putString("last_queue_ids", boundedQueueWindow(queueIds, songId).joinToString(","))
            } else if (songId == -1L) {
                editor.remove("last_queue_ids")
            }
            if (commit) {
                editor.commit()
            } else {
                editor.apply()
            }
        }
    }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long, queueIds: List<Long> = emptyList()) {
        val safePos = positionMs.coerceAtLeast(0L)
        val bounded = if (queueIds.isNotEmpty()) boundedQueueWindow(queueIds, songId) else emptyList()
        saveLastPlaybackSync(songId, safePos, bounded, commit = false)
        safeEdit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POSITION_MS] = safePos
            if (bounded.isNotEmpty()) {
                it[Keys.LAST_QUEUE_IDS] = bounded.joinToString(",")
            } else if (songId == -1L) {
                it.remove(Keys.LAST_QUEUE_IDS)
            }
        }
    }

    suspend fun saveEqualizerPrefs(prefs: SavedEqualizerPrefs) {
        val bandsStr = prefs.bandLevels.joinToString(",")
        runCatching {
            localeMirrorPrefs.edit()
                .putBoolean("eq_enabled", prefs.enabled)
                .putString("eq_preset", prefs.preset.id)
                .putString("eq_bands", bandsStr)
                .putBoolean("bass_enabled", prefs.bassBoostEnabled)
                .putInt("bass_strength", prefs.bassBoostStrength)
                .putBoolean("virt_enabled", prefs.virtualizerEnabled)
                .putInt("virt_strength", prefs.virtualizerStrength)
                .putBoolean("loud_enabled", prefs.loudnessEnabled)
                .putInt("loud_gain", prefs.loudnessGainMb)
                .putFloat("balance", prefs.balance)
                .commit()
        }
        safeEdit {
            it[Keys.EQ_ENABLED] = prefs.enabled
            it[Keys.EQ_PRESET] = prefs.preset.id
            it[Keys.EQ_BANDS] = bandsStr
            it[Keys.BASS_ENABLED] = prefs.bassBoostEnabled
            it[Keys.BASS_STRENGTH] = prefs.bassBoostStrength
            it[Keys.VIRT_ENABLED] = prefs.virtualizerEnabled
            it[Keys.VIRT_STRENGTH] = prefs.virtualizerStrength
            it[Keys.LOUD_ENABLED] = prefs.loudnessEnabled
            it[Keys.LOUD_GAIN] = prefs.loudnessGainMb
            it[Keys.BALANCE] = prefs.balance
        }
    }

    suspend fun clearCachedPreferences() = withContext(Dispatchers.IO) {
        val bgDir = File(context.filesDir, "backgrounds")
        if (bgDir.exists()) {
            bgDir.listFiles()?.forEach { it.delete() }
        }
        runCatching {
            localeMirrorPrefs.edit()
                .remove("last_song_id")
                .remove("last_position_ms")
                .remove("last_queue_ids")
                .remove("custom_background_uri")
                .commit()
        }
        safeEdit {
            it.remove(Keys.LAST_SONG_ID)
            it.remove(Keys.LAST_POSITION_MS)
            it.remove(Keys.LAST_QUEUE_IDS)
            it.remove(Keys.CUSTOM_BACKGROUND_URI)
        }
    }
}
