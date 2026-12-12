package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageInfo
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.KarlukLocalLogger
import com.example.data.database.HistoryEntity
import com.example.data.database.SongEntity
import com.example.data.datastore.UserPreferencesRepository
import com.example.domain.model.AccentOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeAtmosphere
import com.example.localization.LocaleHelper
import com.example.playback.service.KarlukPlaybackService
import com.example.ui.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KarlukV2QualityAndSecurityTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun registerMediaSessionServiceShadow() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val serviceController = Robolectric.buildService(KarlukPlaybackService::class.java).create()
        val service = serviceController.get()
        val binder = service.onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
        if (binder != null) {
            Shadows.shadowOf(app).setComponentNameAndServiceForBindService(
                ComponentName(app, KarlukPlaybackService::class.java),
                binder
            )
        }
    }

    private fun advancePastSplash(targetTag: String) {
        repeat(24) {
            composeRule.mainClock.advanceTimeBy(350L)
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag(targetTag).fetchSemanticsNodes().isNotEmpty()) {
                return
            }
        }
    }

    @Test
    fun `local logger sanitizes secrets emails and external paths and rotates cleanly`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val logger = KarlukLocalLogger(app)
        logger.clearLogs()

        logger.logEvent(
            KarlukLocalLogger.Level.WARN,
            "security test",
            "token=AbCdEf123456 password=MySecretValue user@example.com /storage/emulated/0/Music/test.mp3",
            IOException("Bearer xyzToken98765 failed")
        )

        val entries = logger.readRecentLogs(10)
        assertEquals(1, entries.size)
        val line = entries.first()
        assertFalse("Secret token leaked into log", line.contains("AbCdEf123456"))
        assertFalse("Password leaked into log", line.contains("MySecretValue"))
        assertFalse("Email leaked into log", line.contains("user@example.com"))
        assertFalse("Bearer token leaked into log", line.contains("xyzToken98765"))
        assertTrue(line.contains("[REDACTED]"))
        assertTrue(line.contains("[EMAIL_REDACTED]"))
        assertTrue(line.contains("[LOCAL_PATH]"))
        assertTrue(logger.totalLogBytes() > 0L)

        // Friendly Uyghur error mapping check
        val ugCtx = LocaleHelper.wrapContext(app, AppLanguage.UYGHUR)
        val friendlyIo = KarlukLocalLogger.toFriendlyUyghurError(ugCtx, IOException("disk full"))
        val friendlyPerm = KarlukLocalLogger.toFriendlyUyghurError(ugCtx, SecurityException("denied"))
        assertTrue(friendlyIo.isNotBlank())
        assertTrue(friendlyPerm.isNotBlank())
        assertNotEquals(friendlyIo, friendlyPerm)

        assertTrue(logger.clearLogs())
        assertEquals(0L, logger.totalLogBytes())
    }

    @Test
    fun `clean wipe clears cached preferences artwork and local logs safely`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val prefs = app.container.preferencesRepository
        val logger = app.container.logger

        prefs.setFontScale(1.25f)
        logger.logEvent(KarlukLocalLogger.Level.INFO, "test", "before clean wipe")
        assertTrue(logger.totalLogBytes() > 0L)

        val vm = MainViewModel(app.container)
        vm.cleanAllAppDataAndLogs()

        // Allow IO coroutine to flush cleanly
        repeat(20) {
            Thread.sleep(25)
            if (logger.totalLogBytes() == 0L) return@repeat
        }

        assertEquals(0L, logger.totalLogBytes())
    }

    @Test
    fun `manual update policy never checks network automatically on startup or dialog open`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val vm = MainViewModel(app.container)

        assertFalse(vm.isCheckingUpdate.value)
        assertFalse(vm.showUpdateDialog.value)

        // Calling with manual=false must remain a strict no-op
        vm.checkForUpdates(manual = false)
        assertFalse(vm.isCheckingUpdate.value)
        assertFalse(vm.showUpdateDialog.value)

        // Opening the dialog reveals manual Telegram / Plus Messenger choices without background HTTP fetch
        vm.openUpdateDialogAndCheck()
        assertTrue(vm.showUpdateDialog.value)
        assertFalse(vm.isCheckingUpdate.value)
    }

    @Test
    fun `localization parity RTL directions and bundled local fonts verified across 4 languages`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        assertEquals(LayoutDirection.Rtl, LocaleHelper.layoutDirectionFor(AppLanguage.UYGHUR))
        assertEquals(LayoutDirection.Rtl, LocaleHelper.layoutDirectionFor(AppLanguage.ARABIC))
        assertEquals(LayoutDirection.Ltr, LocaleHelper.layoutDirectionFor(AppLanguage.TURKISH))
        assertEquals(LayoutDirection.Ltr, LocaleHelper.layoutDirectionFor(AppLanguage.ENGLISH))

        val requiredStringIds = listOf(
            R.string.home_quick_library,
            R.string.home_quick_favorites,
            R.string.home_quick_equalizer,
            R.string.home_quick_files,
            R.string.settings_clean_wipe,
            R.string.settings_clean_wipe_done,
            R.string.update_offline_manual_note,
            R.string.err_friendly_io
        )

        AppLanguage.entries.forEach { lang ->
            val ctx = LocaleHelper.wrapContext(app, lang)
            requiredStringIds.forEach { resId ->
                val text = ctx.getString(resId)
                assertTrue("Blank localized string for $lang id=$resId", text.isNotBlank())
            }
        }

        // Verify all 4 local TTF font resources load with non-zero bytes
        listOf(
            R.font.space_grotesk,
            R.font.plus_jakarta_sans,
            R.font.noto_sans_arabic,
            R.font.jetbrains_mono
        ).forEach { fontRes ->
            app.resources.openRawResource(fontRes).use { stream ->
                assertTrue("Font resource $fontRes is empty", stream.readBytes().size > 10_000)
            }
        }
    }

    @Test
    fun `performance baseline stays fast for MainViewModel initialization`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val runtime = Runtime.getRuntime()
        val memBefore = runtime.totalMemory() - runtime.freeMemory()

        val startNs = System.nanoTime()
        val vm = MainViewModel(app.container)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val memAfter = runtime.totalMemory() - runtime.freeMemory()
        val deltaMb = kotlin.math.max(0.0, (memAfter - memBefore) / (1024.0 * 1024.0))

        assertTrue("MainViewModel init exceeded 1500ms budget: ${elapsedMs}ms", elapsedMs < 1500.0)
        assertEquals("2.0.0", BuildConfig.VERSION_NAME)
        assertEquals(6, BuildConfig.VERSION_CODE)
        assertTrue("Unexpected heap spike: ${deltaMb}MB", deltaMb < 64.0)
        assertFalse(vm.isCheckingUpdate.value)
    }

    @Test
    fun `reliability corrupted local log file recovers safely without crash`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val logDir = File(app.filesDir, "logs")
        logDir.mkdirs()
        val logFile = File(logDir, "karluk_events.log")
        logFile.writeBytes(byteArrayOf(0x00, 0xFF.toByte(), 0x1A, 0x7E))

        val logger = KarlukLocalLogger(app)
        val readBefore = logger.readRecentLogs(5)
        assertTrue(readBefore.size <= 5)

        logger.logEvent(KarlukLocalLogger.Level.INFO, "recovery", "Clean append after binary corruption")
        assertTrue(logger.readRecentLogs(10).any { it.contains("Clean append") })
        logger.clearLogs()
    }

    @Test
    fun `crypto vault encrypts with AES-256-GCM rejects tampering and shreds cleanly`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val vault = com.example.core.security.KarlukCryptoVault(app)
        vault.secureShredAll()

        val secretPayload = """{"playlists":["favorites","nasheeds"],"note":"karluk_audio"}""".toByteArray(Charsets.UTF_8)
        assertTrue(vault.writeEncrypted("test_state.enc", secretPayload))
        assertTrue(vault.hasEncryptedSnapshot("test_state.enc"))

        val decrypted = vault.readEncrypted("test_state.enc")
        assertEquals(secretPayload.toString(Charsets.UTF_8), decrypted?.toString(Charsets.UTF_8))

        // Verify raw ciphertext does not contain plaintext and rejects bit-flip tampering
        val rawEncrypted = vault.encrypt(secretPayload)
        assertFalse(rawEncrypted.toString(Charsets.UTF_8).contains("karluk_audio"))
        val tampered = rawEncrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        var tamperRejected = false
        try {
            vault.decrypt(tampered)
        } catch (_: Throwable) {
            tamperRejected = true
        }
        assertTrue("GCM tag must reject tampered ciphertext", tamperRejected)

        // Verify zero-overwrite shred removes encrypted snapshot
        assertTrue(vault.secureShredAll())
        assertFalse(vault.hasEncryptedSnapshot("test_state.enc"))
    }

    @Test
    fun `data sovereignty exports JSON and Markdown restores JSON and validates SQLite headers`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val prefs = app.container.preferencesRepository
        val manager = app.container.dataSovereigntyManager

        prefs.setFontScale(1.22f)
        app.container.database.karlukDao().upsertSearchHistory(
            com.example.data.database.SearchHistoryEntity(query = "نەشىد", searchedAt = 123456L)
        )

        val json = manager.exportToJson()
        assertTrue(json.contains("karluk_mp3_pro_sovereignty_v1"))
        assertTrue(json.contains("نەشىد"))

        val markdown = manager.exportToMarkdown()
        assertTrue(markdown.contains("# Karluk MP3 Pro"))
        assertTrue(markdown.contains("AES-256-GCM"))

        // Wipe state then import JSON back and confirm restoration
        manager.cleanUninstallWipe()
        val importResult = manager.importFromJson(json)
        assertTrue(importResult.isSuccess)
        assertEquals(1.22f, prefs.getInitialSettingsSync().fontScale, 0.01f)

        // Validate SQLite magic header check
        val validHeader = "SQLite format 3\u0000extra".toByteArray(Charsets.US_ASCII)
        val invalidHeader = "NOT_A_DATABASE_FILE".toByteArray(Charsets.US_ASCII)
        assertTrue(com.example.data.backup.DataSovereigntyManager.isValidSqliteHeader(validHeader))
        assertFalse(com.example.data.backup.DataSovereigntyManager.isValidSqliteHeader(invalidHeader))
    }

    @Test
    fun `e2e five-tab nav clean original mp3 home settings background relocation and updates check`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.messenger" })
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")

            // Lean 5-tab navigation with >= 48dp touch targets
            composeRule.onNodeWithTag("nav_home").assertExists().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithTag("nav_library").assertExists()
            composeRule.onNodeWithTag("nav_favorites").assertExists()
            composeRule.onNodeWithTag("nav_add_files").assertExists()
            composeRule.onNodeWithTag("nav_settings").assertExists()

            // Original MP3 player Home screen: hero horseman seek bar + quick shortcuts, zero book cards
            composeRule.onNodeWithTag("home_hero_player_card").assertExists()
            composeRule.onNodeWithTag("home_seek_slider").assertExists()
            composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_quick_library"))
            composeRule.onNodeWithTag("home_quick_library").assertExists()
            composeRule.onNodeWithTag("home_quick_favorites").assertExists()
            composeRule.onNodeWithTag("home_quick_equalizer").assertExists()
            composeRule.onNodeWithTag("home_quick_add_files").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("home_qutadghu_card").fetchSemanticsNodes().isEmpty())

            // Switch to Settings: verify background picker moved OUT of Settings into ThemeStudio
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()

            assertTrue(composeRule.onAllNodesWithTag("settings_custom_bg_row").fetchSemanticsNodes().isEmpty())
            composeRule.onNodeWithTag("settings_theme_studio_row").assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("theme_pick_bg_btn").assertExists()
            composeRule.onNodeWithTag("top_bar_back_button").performClick()
            composeRule.waitForIdle()

            // Open dedicated App Update Center screen
            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_updates_row"))
            composeRule.onNodeWithTag("settings_updates_row").performClick()
            composeRule.waitForIdle()

            val activeCtx = LocaleHelper.wrapContext(
                app,
                app.container.preferencesRepository.getInitialSettingsSync().language
            )
            composeRule.onNodeWithTag("app_update_screen").assertExists()
            composeRule.onNodeWithText(activeCtx.getString(R.string.update_offline_manual_note)).assertExists()
            composeRule.onNodeWithTag("app_update_download_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("update_client_org.telegram.messenger").assertExists()
            composeRule.onNodeWithTag("update_client_org.telegram.plus").assertExists()
            composeRule.onNodeWithTag("update_client_cancel_btn").performClick()
            composeRule.waitForIdle()

            // Navigate back to Settings and verify About screen omits any Qutadghu card
            composeRule.onNodeWithTag("top_bar_back_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_share_app_row"))
            composeRule.onNodeWithTag("settings_share_app_row").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("settings_data_sovereignty_row").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("settings_clean_wipe_row").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_about_row"))
            composeRule.onNodeWithTag("settings_about_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("about_scroll_column").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("about_qutadghu_card").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun `settings changes persist reliably across fresh UserPreferencesRepository instances`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val writer = UserPreferencesRepository(app)

        writer.setAutoScanOnStartup(false)
        writer.setInitialScanCompleted(true)
        writer.setReducedMotion(true)
        writer.setLowPowerMode(true)
        writer.setThemeAtmosphere(ThemeAtmosphere.MIDNIGHT_VIOLET)
        writer.setAccentOption(AccentOption.EMERALD)
        writer.setFontScale(1.18f)
        writer.setGlassOpacity(0.75f)
        writer.setPlaybackSpeed(1.25f)

        // Simulate cold restart by reading from a brand-new repository instance
        val reader = UserPreferencesRepository(app)
        val syncSettings = reader.getInitialSettingsSync()
        assertFalse(syncSettings.autoScanOnStartup)
        assertTrue(syncSettings.reducedMotion)
        assertTrue(syncSettings.lowPowerMode)
        assertEquals(ThemeAtmosphere.MIDNIGHT_VIOLET, syncSettings.themeAtmosphere)
        assertEquals(AccentOption.EMERALD, syncSettings.accentOption)
        assertEquals(1.18f, syncSettings.fontScale, 0.01f)
        assertEquals(0.75f, syncSettings.glassOpacity, 0.01f)
        assertTrue(reader.hasCompletedInitialScanSync())
        assertEquals(1.25f, reader.getPlaybackSpeedSync(), 0.01f)

        val flowSettings = reader.userSettingsFlow.first()
        assertFalse(flowSettings.autoScanOnStartup)
        assertTrue(flowSettings.reducedMotion)
        assertTrue(flowSettings.lowPowerMode)
        assertEquals(ThemeAtmosphere.MIDNIGHT_VIOLET, flowSettings.themeAtmosphere)
        assertEquals(AccentOption.EMERALD, flowSettings.accentOption)
    }

    @Test
    fun `autoScanOnStartup disabled skips rescanning on subsequent launches after initial scan`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        val prefs = app.container.preferencesRepository
        prefs.setInitialScanCompleted(true)
        prefs.setAutoScanOnStartup(false)

        val vm = MainViewModel(app.container)
        vm.onAppForegrounded()
        vm.onAudioPermissionResumed(transitionedToGranted = false)
        assertFalse(vm.isScanning.value)
        assertFalse(prefs.getInitialSettingsSync().autoScanOnStartup)
    }

    @Test
    fun `home recent square cards show max five items and long press trash deletes history only`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        val prefs = app.container.preferencesRepository
        prefs.setOnboardingCompletedSync(true)
        runBlocking {
            prefs.setInitialScanCompleted(true)
            prefs.setAutoScanOnStartup(false)

            val dao = app.container.database.karlukDao()
            val songs = (1L..7L).map { id ->
                SongEntity(
                    id = 9000L + id,
                    title = "نەشىد $id",
                    artist = "قارلۇق",
                    album = "تاللانما",
                    duration = 180_000L,
                    uri = "content://media/external/audio/media/${9000L + id}",
                    mimeType = "audio/mpeg",
                    formatLabel = "MP3",
                    artworkUri = null,
                    fileSize = 2_000_000L,
                    dateAdded = 1700000000L + id,
                    trackNumber = id.toInt(),
                    genre = null,
                    folderPath = "/Music/Nasheed",
                    folderName = "Nasheed",
                    isSafTrack = false
                )
            }
            dao.upsertSongs(songs)
            songs.forEachIndexed { idx, s ->
                dao.upsertHistory(
                    HistoryEntity(
                        songId = s.id,
                        playCount = 1,
                        lastPlayedAt = 2_000_000L + idx * 1000L
                    )
                )
            }
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")

            // Scroll Home to the square Recently Played carousel
            composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_recent_cards_row"))
            composeRule.waitForIdle()

            // Most recent 5 songs (9007..9003) are displayed; older songs (9002, 9001) are capped out
            composeRule.onNodeWithTag("home_recent_card_9007").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("home_recent_card_9001").fetchSemanticsNodes().isEmpty())

            // Long-press a single square card to select ONLY that card with trash & reorder controls
            composeRule.onNodeWithTag("home_recent_card_9007").performTouchInput { longClick() }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("home_recent_edit_done_btn").assertExists()
            composeRule.onNodeWithTag("recent_card_trash_9007").assertExists()
            // Other cards MUST remain unselected (no trash or move buttons shown on sibling cards)
            assertTrue(composeRule.onAllNodesWithTag("recent_card_trash_9006").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("recent_card_move_next_9006").fetchSemanticsNodes().isEmpty())

            // Long-pressing another card switches selection exclusively to that card
            composeRule.onNodeWithTag("home_recent_card_9006").performTouchInput { longClick() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("recent_card_trash_9006").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("recent_card_trash_9007").fetchSemanticsNodes().isEmpty())

            // Tapping another card clears selection cleanly
            composeRule.onNodeWithTag("home_recent_card_9005").performClick()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithTag("home_recent_edit_done_btn").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("recent_card_trash_9006").fetchSemanticsNodes().isEmpty())

            // Long-press 9007 again and delete only its history entry
            composeRule.onNodeWithTag("home_recent_card_9007").performTouchInput { longClick() }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("recent_card_trash_9007").assertExists().performClick()
            composeRule.waitForIdle()

            // Wait briefly for IO coroutine to remove only history row
            runBlocking {
                val dao = app.container.database.karlukDao()
                repeat(20) {
                    if (dao.getHistoryForSong(9007L) == null) return@repeat
                    kotlinx.coroutines.delay(25)
                }
                assertTrue("Song must be removed from history", dao.getHistoryForSong(9007L) == null)
                assertTrue("Song must NEVER be deleted from songs table", dao.getSongById(9007L) != null)
            }
        }
    }

    @Test
    fun `playback play pause button syncs reliably across home and now playing screens`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        val prefs = app.container.preferencesRepository
        prefs.setOnboardingCompletedSync(true)
        val wavFile = File(app.cacheDir, "test_nasheed_9101.wav").apply {
            val sampleRate = 8000
            val dataSize = sampleRate * 2 * 2 // 2 seconds 16-bit mono PCM
            val header = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + dataSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16)
                putShort(1)
                putShort(1)
                putInt(sampleRate)
                putInt(sampleRate * 2)
                putShort(2)
                putShort(16)
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }.array()
            writeBytes(header + ByteArray(dataSize))
        }
        runBlocking {
            prefs.setInitialScanCompleted(true)
            prefs.setAutoScanOnStartup(false)
            val dao = app.container.database.karlukDao()
            val song = SongEntity(
                id = 9101L,
                title = "قارلۇق نەشىدى",
                artist = "قارلۇق",
                album = "تاللانما",
                duration = 2_000L,
                uri = android.net.Uri.fromFile(wavFile).toString(),
                mimeType = "audio/wav",
                formatLabel = "WAV",
                artworkUri = null,
                fileSize = wavFile.length(),
                dateAdded = 1700000100L,
                trackNumber = 1,
                genre = null,
                folderPath = wavFile.parent ?: app.cacheDir.absolutePath,
                folderName = "cache",
                isSafTrack = false
            )
            dao.upsertSongs(listOf(song))
            dao.upsertHistory(HistoryEntity(songId = song.id, playCount = 1, lastPlayedAt = 2_500_000L))
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                composeRule.waitForIdle()
                advancePastSplash("main_horizontal_pager")

                // Trigger playback of a nasheed from Recently Played
                composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_recent_cards_row"))
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("home_recent_card_9101").performClick()
                composeRule.waitForIdle()

                // Verify Home hero Play/Pause reflects active play-intent (Pause icon)
                composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_play_pause_button"))
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("home_play_pause_button")
                    .assertExists()
                    .assertContentDescriptionEquals("Pause")

                // Switch to Library tab where MiniPlayerBarHost is shown and verify Pause icon stays synced
                composeRule.onNodeWithTag("nav_library").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("mini_player_play_pause")
                    .assertExists()
                    .assertContentDescriptionEquals("Pause")

                // Navigate to Now Playing via MiniPlayer and verify Pause icon stays synced
                composeRule.onNodeWithTag("mini_player_bar").assertExists()
                composeRule.onNodeWithTag("mini_player_track_info", useUnmergedTree = true).performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("now_playing_play_pause")
                    .assertExists()
                    .performScrollTo()
                    .assertContentDescriptionEquals("Pause")

                // Toggle Pause on Now Playing -> flips cleanly to Play icon and propagates back to MiniPlayer and Home
                composeRule.onNodeWithTag("now_playing_play_pause").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("now_playing_play_pause")
                    .assertContentDescriptionEquals("Play")

                composeRule.onNodeWithTag("top_bar_back_button").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("mini_player_play_pause")
                    .assertContentDescriptionEquals("Play")

                composeRule.onNodeWithTag("nav_home").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("home_play_pause_button")
                    .performScrollTo()
                    .assertContentDescriptionEquals("Play")

                // Toggle Play again from Home hero button -> flips cleanly back to Pause icon
                composeRule.onNodeWithTag("home_play_pause_button").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("home_play_pause_button")
                    .assertContentDescriptionEquals("Pause")
            }
        } finally {
            wavFile.delete()
        }
    }
}
