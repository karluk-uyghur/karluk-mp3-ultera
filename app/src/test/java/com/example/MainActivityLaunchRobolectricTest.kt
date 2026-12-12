package com.example

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.media3.session.MediaSessionService
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.FavoriteEntity
import com.example.data.database.HistoryEntity
import com.example.data.database.KarlukDatabase
import com.example.data.database.SongEntity
import com.example.data.datastore.UserPreferencesRepository
import com.example.data.media.MediaScanner
import com.example.data.repository.MusicRepository
import com.example.data.update.AppUpdateChecker
import com.example.domain.model.AppLanguage
import com.example.domain.model.SortOption
import com.example.playback.service.KarlukPlaybackService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchRobolectricTest {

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
        repeat(20) {
            composeRule.mainClock.advanceTimeBy(350L)
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithTag(targetTag).fetchSemanticsNodes().isNotEmpty()) {
                return
            }
        }
    }

    @Test
    fun `cold start MainActivity advances from splash into onboarding and switches languages`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        app.container.preferencesRepository.setOnboardingCompletedSync(false)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("splash_brand_letters").assertExists()

            advancePastSplash("onboarding_grant_button")
            composeRule.onNodeWithTag("onboarding_grant_button").assertExists()
            composeRule.onNodeWithTag("onboarding_pick_folder_button").assertExists()

            // Verify switching languages cleanly without crashing
            composeRule.onNodeWithTag("onboarding_lang_en").performClick()
            composeRule.waitForIdle()
            assertEquals(
                AppLanguage.ENGLISH,
                app.container.preferencesRepository.getInitialSettingsSync().language
            )
        }
    }

    @Test
    fun `returning user with onboardingCompleted true but missing audio permission sees onboarding`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("onboarding_grant_button")
            composeRule.onNodeWithTag("onboarding_grant_button").assertExists()
            composeRule.onNodeWithTag("onboarding_lang_ug").assertExists()
        }
    }

    @Test
    fun `returning user MainActivity navigates across all main tabs with saved library and playback`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        val prefs = app.container.preferencesRepository
        prefs.setOnboardingCompletedSync(true)
        prefs.setLibrarySortOptionSync(SortOption.DURATION)

        runBlocking {
            val dao = app.container.database.karlukDao()
            dao.upsertSongs(
                listOf(
                    SongEntity(
                        id = 101L,
                        title = "گۈزەل نەشىد",
                        artist = "قارىم",
                        album = "تۈركۈم",
                        duration = 180_000L,
                        uri = "content://media/external/audio/media/101",
                        mimeType = "audio/mpeg",
                        formatLabel = "MP3",
                        artworkUri = null,
                        fileSize = 4096L,
                        dateAdded = 1000L,
                        trackNumber = 1,
                        genre = "Nasheed",
                        folderPath = "/storage/emulated/0/Music",
                        folderName = "Music",
                        isSafTrack = false
                    ),
                    SongEntity(
                        id = 102L,
                        title = "دەئۋەت دەرسى",
                        artist = "ئۇستاز",
                        album = "تۈركۈم",
                        duration = 240_000L,
                        uri = "content://media/external/audio/media/102",
                        mimeType = "audio/opus",
                        formatLabel = "OPUS",
                        artworkUri = null,
                        fileSize = 8192L,
                        dateAdded = 2000L,
                        trackNumber = 2,
                        genre = "Speech",
                        folderPath = "/storage/emulated/0/Download",
                        folderName = "Download",
                        isSafTrack = false
                    )
                )
            )
            dao.insertFavorite(FavoriteEntity(songId = 101L))
            dao.upsertHistory(HistoryEntity(songId = 101L, playCount = 3, lastPlayedAt = 5000L))
        }
        prefs.saveLastPlaybackSync(songId = 101L, positionMs = 15_000L, queueIds = listOf(101L, 102L), commit = true)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")
            composeRule.onNodeWithTag("main_horizontal_pager").assertExists()

            listOf("nav_library", "nav_favorites", "nav_add_files", "nav_settings", "nav_home").forEach { tag ->
                composeRule.onNodeWithTag(tag).performClick()
                composeRule.waitForIdle()
            }

            scenario.onActivity { activity ->
                assertNotNull(activity)
            }
        }
    }

    @Test
    fun `more than 999 songs does not crash SQLite during diff delete or batch approve`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = KarlukDatabase.getInstance(context)
        val dao = db.karlukDao()
        val repo = MusicRepository(context, dao, MediaScanner(context))

        val songs = (1..1500).map { idx ->
            SongEntity(
                id = idx.toLong(),
                title = "Nasheed $idx",
                artist = "Reciter",
                album = "Album",
                duration = 120_000L,
                uri = "content://media/external/audio/media/$idx",
                mimeType = "audio/mpeg",
                formatLabel = "MP3",
                artworkUri = null,
                fileSize = 2048L,
                dateAdded = idx.toLong(),
                trackNumber = idx,
                genre = null,
                folderPath = "/storage/emulated/0/Music",
                folderName = "Music",
                isSafTrack = false,
                isFilteredMusic = idx % 2 == 0,
                isUserApprovedNasheed = false
            )
        }
        songs.chunked(500).forEach { dao.upsertSongs(it) }

        val keepIds = (1L..1250L).toList()
        repo.approveFilteredSongsAsNasheed(keepIds)

        val storedMediaIds = dao.getMediaStoreSongIdsOnce()
        val idsToDelete = storedMediaIds.filter { it > 200L }
        idsToDelete.chunked(500).forEach { dao.deleteMediaStoreSongsByIdsBatch(it) }

        val remaining = dao.getAllSongsOnce()
        assertEquals(200, remaining.size)
        val approved = remaining.first { it.id == 2L }
        assertTrue(approved.isUserApprovedNasheed)
        assertFalse(approved.isFilteredMusic)
    }

    @Test
    fun `corrupted datastore preferences recovers cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dsFile = File(context.filesDir, "datastore/karluk_preferences.preferences_pb")
        dsFile.parentFile?.mkdirs()
        dsFile.writeBytes(byteArrayOf(0x7F, 0x00, 0x13, 0x7E, 0x55, 0x44))

        val prefs = UserPreferencesRepository(context)
        val settings = prefs.userSettingsFlow.first()
        assertNotNull(settings)
    }

    @Test
    fun `self healing database recovers cleanly from corrupted sqlite file on disk`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        KarlukDatabase.resetInstanceForTesting()

        val dbFile = context.getDatabasePath("karluk_mp3_pro.db")
        dbFile.parentFile?.mkdirs()
        dbFile.writeBytes("corrupted-non-sqlite-header-bytes-1234567890".toByteArray())

        val recoveredDb = KarlukDatabase.getInstance(context)
        val songs = recoveredDb.karlukDao().getAllSongsOnce()
        assertTrue(songs.isEmpty())
        KarlukDatabase.resetInstanceForTesting()
    }

    @Test
    fun `migration 4 to 5 and 5 to 6 stay idempotent and clean duplicate URIs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "karluk_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS songs (
                                id INTEGER NOT NULL PRIMARY KEY,
                                title TEXT NOT NULL,
                                artist TEXT NOT NULL,
                                album TEXT NOT NULL,
                                duration INTEGER NOT NULL,
                                uri TEXT NOT NULL,
                                mimeType TEXT NOT NULL,
                                formatLabel TEXT NOT NULL,
                                artworkUri TEXT,
                                fileSize INTEGER NOT NULL,
                                dateAdded INTEGER NOT NULL,
                                trackNumber INTEGER,
                                genre TEXT,
                                folderPath TEXT NOT NULL,
                                folderName TEXT NOT NULL,
                                isSafTrack INTEGER NOT NULL,
                                isFavorite INTEGER NOT NULL DEFAULT 0
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.use { db ->
            db.execSQL(
                """
                INSERT INTO songs (id, title, artist, album, duration, uri, mimeType, formatLabel, artworkUri, fileSize, dateAdded, trackNumber, genre, folderPath, folderName, isSafTrack, isFavorite)
                VALUES (1, 'A', 'X', 'Alb', 1000, 'content://dup', 'audio/mpeg', 'MP3', NULL, 100, 1, 1, NULL, '/m', 'm', 0, 0),
                       (2, 'A2', 'X', 'Alb', 1000, 'content://dup', 'audio/mpeg', 'MP3', NULL, 100, 2, 2, NULL, '/m', 'm', 0, 0)
                """.trimIndent()
            )
            KarlukDatabase.MIGRATION_4_5.migrate(db)
            KarlukDatabase.MIGRATION_4_5.migrate(db)
            KarlukDatabase.MIGRATION_5_6.migrate(db)
            KarlukDatabase.MIGRATION_5_6.migrate(db)

            val cols = HashSet<String>()
            db.query("PRAGMA table_info(`songs`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0) cols.add(cursor.getString(nameIdx))
                }
            }
            assertTrue("isFilteredMusic" in cols)
            assertTrue("isUserApprovedNasheed" in cols)

            db.query("SELECT COUNT(*) FROM songs WHERE uri = 'content://dup'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `openTelegramChannel launches iMe Telegram client directly when installed`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "com.iMe.android" })

        val launched = AppUpdateChecker.openTelegramChannel(app)
        assertTrue(launched)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(Intent.ACTION_VIEW, startedIntent.action)
        assertEquals("com.iMe.android", startedIntent.`package`)
        assertEquals("tg://resolve?domain=aplirim2026", startedIntent.dataString)
    }

    @Test
    fun `openTelegramChannel launches Plus Messenger directly when installed`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        val clients = AppUpdateChecker.getInstalledTelegramClients(app)
        assertEquals(listOf("org.telegram.plus"), clients.map { it.packageName })

        val launched = AppUpdateChecker.openTelegramChannel(app)
        assertTrue(launched)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals("org.telegram.plus", startedIntent.`package`)
        assertEquals("tg://resolve?domain=aplirim2026", startedIntent.dataString)
    }

    @Test
    fun `openTelegramChannel offers chooser when both Telegram and Plus Messenger are installed`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.messenger" })
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        val clients = AppUpdateChecker.getInstalledTelegramClients(app)
        assertTrue(clients.any { it.packageName == "org.telegram.messenger" })
        assertTrue(clients.any { it.packageName == "org.telegram.plus" })

        val launched = AppUpdateChecker.openTelegramChannel(app)
        assertTrue(launched)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(Intent.ACTION_CHOOSER, startedIntent.action)
        val initial = startedIntent.getParcelableArrayExtra(Intent.EXTRA_INITIAL_INTENTS)
        assertNotNull(initial)
        assertTrue(initial!!.size >= 2)
    }

    @Test
    fun `shareApp targets Plus Messenger explicitly when requested`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        val shared = com.example.core.common.ShareUtils.shareApp(app, targetPackage = "org.telegram.plus")
        assertTrue(shared)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(Intent.ACTION_SEND, startedIntent.action)
        assertEquals("org.telegram.plus", startedIntent.`package`)
    }

    @Test
    fun `user preferences persist fontScale and widened glassOpacity bounds`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        prefs.setFontScale(1.32f)
        prefs.setGlassOpacity(0.78f)
        val updated = prefs.userSettingsFlow.first()
        assertEquals(1.32f, updated.fontScale, 0.01f)
        assertEquals(0.78f, updated.glassOpacity, 0.01f)

        prefs.setFontScale(0.50f)
        prefs.setGlassOpacity(-0.20f)
        val clamped = prefs.userSettingsFlow.first()
        assertEquals(0.85f, clamped.fontScale, 0.001f)
        assertEquals(0.00f, clamped.glassOpacity, 0.001f)
    }

    @Test
    fun `settings screen omits standalone text color row and theme studio shows font size and glass controls`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_theme_studio_row").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("settings_text_color_row").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithTag("settings_theme_studio_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("theme_font_size_slider"))
            composeRule.onNodeWithTag("theme_font_size_slider").assertExists()

            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("theme_glass_opacity_slider"))
            composeRule.onNodeWithTag("theme_glass_opacity_slider").assertExists()
        }
    }

    @Test
    fun `settings share and dedicated app update screen present Telegram picker while about auto-scrolls without updates`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)
        val pm = Shadows.shadowOf(app.packageManager)
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.messenger" })
        pm.installPackage(PackageInfo().apply { packageName = "org.telegram.plus" })

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_share_app_row"))
            composeRule.onNodeWithTag("settings_share_app_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("share_dialog_client_org.telegram.messenger").assertExists()
            composeRule.onNodeWithTag("share_dialog_client_org.telegram.plus").assertExists()
            composeRule.onNodeWithTag("share_dialog_other_apps").assertExists()

            composeRule.onNodeWithTag("share_dialog_cancel_btn").performClick()
            composeRule.waitForIdle()

            // About screen has auto-scroll toggle and does NOT embed update buttons
            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_about_row"))
            composeRule.onNodeWithTag("settings_about_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("about_scroll_column").assertExists()
            composeRule.onNodeWithTag("about_autoscroll_toggle_btn").assertExists()
            assertTrue(composeRule.onAllNodesWithTag("about_telegram_card").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("about_download_latest_btn").fetchSemanticsNodes().isEmpty())

            composeRule.onNodeWithTag("top_bar_back_button").performClick()
            composeRule.waitForIdle()

            // Dedicated App Update screen opened from Settings
            composeRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_updates_row"))
            composeRule.onNodeWithTag("settings_updates_row").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("app_update_screen").assertExists()
            composeRule.onNodeWithTag("app_update_download_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("update_client_org.telegram.messenger").assertExists()
            composeRule.onNodeWithTag("update_client_org.telegram.plus").assertExists()
            composeRule.onNodeWithTag("update_client_system_chooser").assertExists()
        }
    }

    @Test
    fun `home idkah 50-wisdom card filters across 3 categories and rotates cleanly without full book screens`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")

            composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_qutadghu_card"))
            composeRule.onNodeWithTag("home_qutadghu_card").assertExists()
            composeRule.onNodeWithTag("qb_carousel_counter_label").assertExists()
            composeRule.onNodeWithTag("qb_carousel_active_title").assertExists()

            // No full-book reader buttons or center book tab
            assertTrue(composeRule.onAllNodesWithTag("qb_home_open_btn").fetchSemanticsNodes().isEmpty())
            assertTrue(composeRule.onAllNodesWithTag("nav_idkah").fetchSemanticsNodes().isEmpty())

            // Filter by each of the 3 curated wisdom categories
            composeRule.onNodeWithTag("wisdom_cat_ethics").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qb_carousel_next_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("wisdom_cat_statecraft").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qb_carousel_prev_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("wisdom_cat_social").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qb_carousel_pause_btn").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `nasheeds library omits books switcher and three-dot menu switches categories and sort smoothly`() {
        val app = ApplicationProvider.getApplicationContext<KarlukMp3ProApp>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
        app.container.preferencesRepository.setOnboardingCompletedSync(true)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            advancePastSplash("main_horizontal_pager")

            // Nasheeds tab must be strictly Nasheeds (no Qutadghu Books switcher)
            composeRule.onNodeWithTag("nav_library").performClick()
            composeRule.waitForIdle()
            assertTrue(composeRule.onAllNodesWithTag("library_mode_books").fetchSemanticsNodes().isEmpty())

            // Open Library 3-dot menu and verify Rescan, Multi-select, Categories, and Sort actions work
            composeRule.onNodeWithTag("library_more_menu_btn").assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("library_rescan_btn").assertExists()
            composeRule.onNodeWithTag("library_multiselect_btn").assertExists()
            composeRule.onNodeWithTag("library_sort_duration").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("library_tab_3").performScrollTo().assertExists().performClick()
            composeRule.waitForIdle()
        }
    }
}
