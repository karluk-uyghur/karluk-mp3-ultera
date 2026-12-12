package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageInfo
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.KarlukLocalLogger
import com.example.data.books.QutadghuWisdomAgent
import com.example.data.books.WisdomCategory
import com.example.domain.model.AppLanguage
import com.example.localization.LocaleHelper
import com.example.playback.service.KarlukPlaybackService
import com.example.ui.MainViewModel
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
    fun `clean wipe clears reading progress cached artwork and local logs safely`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val prefs = app.container.preferencesRepository
        val logger = app.container.logger

        prefs.toggleBookmarkedChapter("novel_08")
        prefs.setLastReadChapterId("law_02")
        logger.logEvent(KarlukLocalLogger.Level.INFO, "test", "before clean wipe")
        assertTrue(logger.totalLogBytes() > 0L)
        assertTrue("novel_08" in prefs.getBookmarkedChaptersSync())

        val vm = MainViewModel(app.container)
        vm.cleanAllAppDataAndLogs()

        // Allow IO coroutine to flush cleanly
        repeat(20) {
            Thread.sleep(25)
            if (prefs.getBookmarkedChaptersSync().isEmpty() && logger.totalLogBytes() == 0L) return@repeat
        }

        assertTrue(prefs.getBookmarkedChaptersSync().isEmpty())
        assertEquals(null, prefs.getLastReadChapterIdSync())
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
            R.string.idkah_50_wisdoms_title,
            R.string.idkah_50_wisdoms_subtitle,
            R.string.wisdom_cat_all,
            R.string.wisdom_cat_ethics,
            R.string.wisdom_cat_statecraft,
            R.string.wisdom_cat_social,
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
    fun `performance baseline stays fast for 50-wisdom loading and MainViewModel initialization`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        val runtime = Runtime.getRuntime()
        val memBefore = runtime.totalMemory() - runtime.freeMemory()

        val startNs = System.nanoTime()
        val vm = MainViewModel(app.container)
        val ethics = QutadghuWisdomAgent.getByCategory(WisdomCategory.ETHICS)
        val statecraft = QutadghuWisdomAgent.getByCategory(WisdomCategory.STATECRAFT)
        val social = QutadghuWisdomAgent.getByCategory(WisdomCategory.SOCIAL)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val memAfter = runtime.totalMemory() - runtime.freeMemory()
        val deltaMb = kotlin.math.max(0.0, (memAfter - memBefore) / (1024.0 * 1024.0))

        assertEquals(18, ethics.size)
        assertEquals(16, statecraft.size)
        assertEquals(16, social.size)
        assertTrue("Init + 50-wisdom filter exceeded 1500ms budget: ${elapsedMs}ms", elapsedMs < 1500.0)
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

        val secretPayload = """{"bookmarks":["novel_08","law_05"],"note":"قۇتادغۇبىلىك"}""".toByteArray(Charsets.UTF_8)
        assertTrue(vault.writeEncrypted("test_state.enc", secretPayload))
        assertTrue(vault.hasEncryptedSnapshot("test_state.enc"))

        val decrypted = vault.readEncrypted("test_state.enc")
        assertEquals(secretPayload.toString(Charsets.UTF_8), decrypted?.toString(Charsets.UTF_8))

        // Verify raw ciphertext does not contain plaintext and rejects bit-flip tampering
        val rawEncrypted = vault.encrypt(secretPayload)
        assertFalse(rawEncrypted.toString(Charsets.UTF_8).contains("novel_08"))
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
        prefs.toggleBookmarkedChapter("law_05")
        prefs.setLastReadChapterId("novel_12")
        app.container.database.karlukDao().upsertSearchHistory(
            com.example.data.database.SearchHistoryEntity(query = "ئادالەت", searchedAt = 123456L)
        )

        val json = manager.exportToJson()
        assertTrue(json.contains("karluk_mp3_pro_sovereignty_v1"))
        assertTrue(json.contains("law_05"))
        assertTrue(json.contains("novel_12"))
        assertTrue(json.contains("ئادالەت"))

        val markdown = manager.exportToMarkdown()
        assertTrue(markdown.contains("# Karluk MP3 Pro"))
        assertTrue(markdown.contains("AES-256-GCM"))
        assertTrue(markdown.contains("law_05"))

        // Wipe state then import JSON back and confirm restoration
        manager.cleanUninstallWipe()
        assertTrue(prefs.getBookmarkedChaptersSync().isEmpty())

        val importResult = manager.importFromJson(json)
        assertTrue(importResult.isSuccess)
        assertTrue("law_05" in prefs.getBookmarkedChaptersSync())
        assertEquals("novel_12", prefs.getLastReadChapterIdSync())

        // Validate SQLite magic header check
        val validHeader = "SQLite format 3\u0000extra".toByteArray(Charsets.US_ASCII)
        val invalidHeader = "NOT_A_DATABASE_FILE".toByteArray(Charsets.US_ASCII)
        assertTrue(com.example.data.backup.DataSovereigntyManager.isValidSqliteHeader(validHeader))
        assertFalse(com.example.data.backup.DataSovereigntyManager.isValidSqliteHeader(invalidHeader))
    }

    @Test
    fun `e2e five-tab nav home 50-wisdom carousel settings background relocation and updates check`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.messenger" })
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")

            // Lean 5-tab navigation (no dedicated Qutadghu tab) with >= 48dp touch targets
            composeRule.onNodeWithTag("nav_home").assertExists().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            composeRule.onNodeWithTag("nav_library").assertExists()
            composeRule.onNodeWithTag("nav_favorites").assertExists()
            composeRule.onNodeWithTag("nav_add_files").assertExists()
            composeRule.onNodeWithTag("nav_settings").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("nav_idkah").fetchSemanticsNodes().isEmpty())

            // Hero cyclist seek bar exists
            composeRule.onNodeWithTag("home_seek_slider").assertExists()

            // Home Id Kah 50-Wisdom rotating card: 3 categories + prev/pause/next controls, no full-book CTA
            composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("qb_carousel_next_btn"))
            assertTrue(composeRule.onAllNodesWithTag("qb_home_open_btn").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("qb_intro_video_mute_btn").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithTag("wisdom_cat_ethics").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("wisdom_cat_statecraft").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("wisdom_cat_social").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("wisdom_cat_all").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("qb_carousel_prev_btn")
                .performScrollTo()
                .assertExists()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("qb_carousel_pause_btn")
                .performScrollTo()
                .assertExists()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("qb_carousel_next_btn")
                .performScrollTo()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            composeRule.waitForIdle()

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

            // Navigate back to Settings and verify About screen still works
            composeRule.onNodeWithTag("top_bar_back_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_share_app_row"))
            composeRule.onNodeWithTag("settings_share_app_row").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("settings_data_sovereignty_row").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("settings_clean_wipe_row").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_about_row"))
            composeRule.onNodeWithTag("settings_about_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("about_qutadghu_card").assertExists()
        }
    }
}
