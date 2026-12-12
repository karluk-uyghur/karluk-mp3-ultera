package com.example

import com.example.core.common.FormatUtils
import com.example.domain.model.AppLanguage
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.LrcParser
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.TextColorOption
import com.example.playback.audio.KarlukAudioProcessor
import com.example.playback.effects.AudioEffectsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KarlukDomainUnitTest {

    @Test
    fun `lrc parser parses synced timestamps and finds active line`() {
        val raw = """
            [ar:Karluk]
            [00:05.00]گۈزەل ئاۋاز
            [00:12.50]ئاۋاز ھاياتنىڭ رەڭگى
            [00:25.00]ھەر كۈنى گۈزەل بولىدۇ
        """.trimIndent()

        val parsed = LrcParser.parse(songId = 42L, rawContent = raw)
        assertTrue(parsed.isSynced)
        assertEquals(3, parsed.lines.size)
        assertEquals(-1, LrcParser.findActiveLineIndex(parsed.lines, 2_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(parsed.lines, 6_000L))
        assertEquals(1, LrcParser.findActiveLineIndex(parsed.lines, 13_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(parsed.lines, 30_000L))
    }

    @Test
    fun `lrc parser handles plain lyrics fallback`() {
        val raw = "Line one\nLine two"
        val parsed = LrcParser.parse(songId = 7L, rawContent = raw)
        assertFalse(parsed.isSynced)
        assertEquals(2, parsed.lines.size)
        assertEquals("Line one", parsed.lines[0].text)
    }

    @Test
    fun `format utils formats duration and file size cleanly`() {
        assertEquals("04:15", FormatUtils.formatDuration(255_000L))
        assertEquals("1:01:05", FormatUtils.formatDuration(3_665_000L))
        assertEquals("1.5 MB", FormatUtils.formatFileSize(1_572_864L))
    }

    @Test
    fun `app language resolves codes accurately`() {
        assertEquals(AppLanguage.UYGHUR, AppLanguage.fromCode("ug"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("tr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    }

    @Test
    fun `audio effects manager provides software dsp bands and effects without hardware session`() {
        val processor = KarlukAudioProcessor()
        val manager = AudioEffectsManager(processor)
        val initial = manager.state.value

        assertTrue(initial.isEqualizerSupported)
        assertTrue(initial.isBassBoostSupported)
        assertTrue(initial.isVirtualizerSupported)
        assertTrue(initial.isLoudnessSupported)
        assertEquals(5, initial.bands.size)

        manager.setEqualizerEnabled(true)
        manager.applyPreset(EqualizerPreset.ROCK)
        manager.setBassBoost(true, 650)
        manager.setVirtualizer(true, 500)
        manager.setLoudnessEnhancer(true, 800)
        manager.setBalance(-0.25f)

        val updated = manager.state.value
        assertTrue(updated.isEqualizerEnabled)
        assertEquals(EqualizerPreset.ROCK, updated.activePreset)
        assertTrue(processor.softwareEqEnabled)
        assertTrue(processor.softwareBassEnabled)
        assertEquals(650, processor.softwareBassStrength)
        assertTrue(processor.softwareVirtualizerEnabled)
        assertTrue(processor.softwareLoudnessEnabled)
        assertEquals(-0.25f, processor.balance, 0.001f)
    }

    @Test
    fun `preconfigured equalizer presets shape 5-band curves accurately and auto-enable on interactive selection`() {
        val processor = KarlukAudioProcessor()
        val manager = AudioEffectsManager(processor)

        // Interactive selection of Bass Boost auto-enables EQ and emphasizes low bands (60Hz & 230Hz)
        assertFalse(manager.state.value.isEqualizerEnabled)
        manager.applyPreset(EqualizerPreset.BASS_BOOST, autoEnable = true)
        val bassBoostState = manager.state.value
        assertTrue(bassBoostState.isEqualizerEnabled)
        assertEquals(EqualizerPreset.BASS_BOOST, bassBoostState.activePreset)
        assertEquals(5, bassBoostState.bands.size)
        assertTrue(bassBoostState.bands[0].levelMb > bassBoostState.bands[2].levelMb)
        assertTrue(bassBoostState.bands[1].levelMb > bassBoostState.bands[3].levelMb)

        // Rock applies classic V-shape (lows & highs boosted above scooped mid)
        manager.applyPreset(EqualizerPreset.ROCK, autoEnable = true)
        val rockBands = manager.state.value.bands.map { it.levelMb }
        assertTrue(rockBands[0] > rockBands[2])
        assertTrue(rockBands[4] > rockBands[2])

        // Pop emphasizes mid-range vocals above extremes
        manager.applyPreset(EqualizerPreset.POP, autoEnable = true)
        val popBands = manager.state.value.bands.map { it.levelMb }
        assertTrue(popBands[2] > popBands[0])
        assertTrue(popBands[2] > popBands[4])

        // Classical lifts lows and airy concert highs
        manager.applyPreset(EqualizerPreset.CLASSICAL, autoEnable = true)
        val classicalBands = manager.state.value.bands.map { it.levelMb }
        assertTrue(classicalBands[0] > 0)
        assertTrue(classicalBands[4] > classicalBands[2])

        // Acoustic & Treble Boost also apply distinct 5-band curves
        manager.applyPreset(EqualizerPreset.TREBLE_BOOST, autoEnable = true)
        val trebleBands = manager.state.value.bands.map { it.levelMb }
        assertTrue(trebleBands[4] > trebleBands[0])

        manager.applyPreset(EqualizerPreset.ACOUSTIC, autoEnable = true)
        assertTrue(manager.state.value.bands.all { it.levelMb > 0 })

        // Manual slider change switches activePreset to CUSTOM
        manager.setBandLevel(2, 400)
        assertEquals(EqualizerPreset.CUSTOM, manager.state.value.activePreset)

        // Flat resets all 5 bands to 0 mB
        manager.applyPreset(EqualizerPreset.FLAT)
        assertEquals(EqualizerPreset.FLAT, manager.state.value.activePreset)
        assertTrue(manager.state.value.bands.all { it.levelMb == 0.toShort() })

        // Persistence ID lookup resolves every preset safely
        EqualizerPreset.entries.forEach { preset ->
            assertEquals(preset, EqualizerPreset.fromId(preset.id))
        }
        assertEquals(EqualizerPreset.FLAT, EqualizerPreset.fromId("unknown_preset"))
    }

    @Test
    fun `audio processor reacts selectively to low mid high frequencies and decays cleanly on silence`() {
        fun feedTone(freqHz: Double): FloatArray {
            val processor = KarlukAudioProcessor()
            val format = androidx.media3.common.audio.AudioProcessor.AudioFormat(
                44100,
                2,
                androidx.media3.common.C.ENCODING_PCM_16BIT
            )
            processor.configure(format)
            processor.flush()

            val frameCount = 1024
            val buf = java.nio.ByteBuffer.allocateDirect(frameCount * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frameCount) {
                val t = i / 44100.0
                val s = ((0.6 * kotlin.math.sin(2.0 * Math.PI * freqHz * t)).coerceIn(-0.99, 0.99) * 32767.0).toInt().toShort()
                buf.putShort(s)
                buf.putShort(s)
            }
            buf.flip()
            processor.queueInput(buf)
            return processor.spectrumFlow.value.copyOf()
        }

        // Pure 165Hz bass tone must peak in low bands, not high bands
        val lowBands = feedTone(165.0)
        assertEquals(KarlukAudioProcessor.BAND_COUNT, lowBands.size)
        val lowRegionPeak = lowBands.slice(1..3).max()
        val highRegionOfLow = lowBands.slice(12..15).max()
        assertTrue("Expected low band peak ($lowRegionPeak) > 0.35", lowRegionPeak > 0.35f)
        assertTrue(
            "Expected bass energy ($lowRegionPeak) >> high region ($highRegionOfLow)",
            lowRegionPeak > highRegionOfLow * 2.5f
        )

        // Pure 7500Hz high tone must peak in high bands, not bass bands
        val highBands = feedTone(7500.0)
        val highRegionPeak = highBands.slice(13..15).max()
        val lowRegionOfHigh = highBands.slice(0..3).max()
        assertTrue("Expected high band peak ($highRegionPeak) > 0.35", highRegionPeak > 0.35f)
        assertTrue(
            "Expected high energy ($highRegionPeak) >> low region ($lowRegionOfHigh)",
            highRegionPeak > lowRegionOfHigh * 2.5f
        )

        // Combined 165Hz + 1750Hz + 7500Hz chord drives low, mid, and high regions together while decaying on silence
        val processor = KarlukAudioProcessor()
        val format = androidx.media3.common.audio.AudioProcessor.AudioFormat(
            44100,
            2,
            androidx.media3.common.C.ENCODING_PCM_16BIT
        )
        processor.configure(format)
        processor.flush()

        val activeBuf = java.nio.ByteBuffer.allocateDirect(1024 * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until 1024) {
            val t = i / 44100.0
            val sig = 0.35 * kotlin.math.sin(2.0 * Math.PI * 165.0 * t) +
                0.35 * kotlin.math.sin(2.0 * Math.PI * 1750.0 * t) +
                0.30 * kotlin.math.sin(2.0 * Math.PI * 7500.0 * t)
            val s = (sig.coerceIn(-0.99, 0.99) * 32767.0).toInt().toShort()
            activeBuf.putShort(s)
            activeBuf.putShort(s)
        }
        activeBuf.flip()
        processor.queueInput(activeBuf)

        val multiBands = processor.spectrumFlow.value
        assertTrue("Low peak should be active", multiBands.slice(1..3).max() > 0.25f)
        assertTrue("Mid peak should be active", multiBands.slice(8..10).max() > 0.25f)
        assertTrue("High peak should be active", multiBands.slice(13..15).max() > 0.25f)

        // Feed silent buffers and verify immediate decay toward zero
        repeat(8) {
            val silentBuf = java.nio.ByteBuffer.allocateDirect(512 * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 512) {
                silentBuf.putShort(0)
                silentBuf.putShort(0)
            }
            silentBuf.flip()
            processor.queueInput(silentBuf)
        }
        val decayed = processor.spectrumFlow.value
        assertTrue("Expected rapid decay on silence, max=${decayed.max()}", decayed.max() < 0.02f)
    }

    @Test
    fun `repeat mode option resolves persisted names safely`() {
        assertEquals(RepeatModeOption.OFF, RepeatModeOption.fromName("OFF"))
        assertEquals(RepeatModeOption.ALL, RepeatModeOption.fromName("ALL"))
        assertEquals(RepeatModeOption.ONE, RepeatModeOption.fromName("ONE"))
        assertEquals(RepeatModeOption.OFF, RepeatModeOption.fromName("INVALID"))
    }

    @Test
    fun `text color option resolves persisted ids cleanly`() {
        assertEquals(TextColorOption.AUTO, TextColorOption.fromId("auto"))
        assertEquals(TextColorOption.PURE_WHITE, TextColorOption.fromId("pure_white"))
        assertEquals(TextColorOption.SKY_CYAN, TextColorOption.fromId("sky_cyan"))
        assertEquals(TextColorOption.GOLD_AMBER, TextColorOption.fromId("gold_amber"))
        assertEquals(TextColorOption.EMERALD_MINT, TextColorOption.fromId("emerald_mint"))
        assertEquals(TextColorOption.ROSE_CORAL, TextColorOption.fromId("rose_coral"))
        assertEquals(TextColorOption.OBSIDIAN_BLACK, TextColorOption.fromId("obsidian_black"))
        assertEquals(TextColorOption.AUTO, TextColorOption.fromId("unknown_color"))
    }

    @Test
    fun `app update checker compares semantic versions accurately`() {
        assertTrue(com.example.data.update.AppUpdateChecker.compareVersions("1.2.1", "1.2.0") > 0)
        assertTrue(com.example.data.update.AppUpdateChecker.compareVersions("v2.0.0", "1.9.9") > 0)
        assertEquals(0, com.example.data.update.AppUpdateChecker.compareVersions("1.2.1", "v1.2.1"))
        assertTrue(com.example.data.update.AppUpdateChecker.compareVersions("1.2.0", "1.2.1") < 0)
    }

    @Test
    fun `app update checker parses newer release from telegram html`() {
        val html = """
            <div class="tgme_widget_message_text js-message_text" dir="auto">
                Karluk MP3 Pro v1.3.0 يېڭى نەشرى چىقتى<br/>ئەخلەت چېلىكى ۋە قولدا رەڭ تاللاش قوشۇلدى
            </div>
        """.trimIndent()
        val info = com.example.data.update.AppUpdateChecker.parseChannelHtml(html, currentVersion = "1.2.1")
        assertTrue(info.isUpdateAvailable)
        assertEquals("1.3.0", info.latestVersion)
        assertEquals("https://t.me/aplirim2026", info.downloadUrl)
    }

    @Test
    fun `audio content filter rejects dj remixes instrumentals and music while keeping nasheeds and vocal melodies`() {
        val filter = com.example.data.media.AudioContentFilter

        // Reject DJ / Remix / Club / EDM / Instrumental / Instrument solos across EN, UG, AR, TR
        assertTrue(filter.isExcludedMusicTrack(title = "Summer Club Mix DJ", artist = "DJ Tiesto"))
        assertTrue(filter.isExcludedMusicTrack(title = "ئۇسسۇل رېمىكىس دىجى 2026", displayName = "dj_mix.mp3"))
        assertTrue(filter.isExcludedMusicTrack(title = "Sad Piano Solo Instrumental", genre = "Instrumental"))
        assertTrue(filter.isExcludedMusicTrack(title = "دۇتتار چالغۇ مۇزىكىسى", artist = "چالغۇ"))
        assertTrue(filter.isExcludedMusicTrack(title = "موسيقى هادئة بالعود والكمان", artist = "عزف"))
        assertTrue(filter.isExcludedMusicTrack(title = "Hareketli Oyun Havası Bağlama", genre = "Pop"))

        // Preserve Nasheeds, Quran, Ilahi, vocal-only and melodies (including inside /Music/)
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "گۈزەل نەشىد - تىنىچ ئاھاڭ",
                artist = "قارىم",
                album = "تۈركۈم 1",
                folderPath = "/storage/emulated/0/Music/Nasheeds"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "نەشىد مۇزىكىسىز پەقەت ئاۋاز",
                artist = "ئەلفۇرقان",
                displayName = "nasheed_no_music.mp3"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "نشيد جميل بدون موسيقى",
                artist = "مشاري",
                genre = "Nasheed"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "Güzel İlahi - Rapsodi Değil",
                artist = "Abdurrahman Önül",
                genre = "İlahi"
            )
        )

        // Preserve Dawah, sermons, lectures, and Ahang even when tagged with commercial genres or folders
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "دەئۋەت - ھەقىقەت يولى",
                artist = "ئۇستاز",
                genre = "Pop",
                folderPath = "/storage/emulated/0/Download/Telegram"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "مۇزىكا ھەققىدە دەئۋەت",
                artist = "دەئۋەتچى",
                displayName = "dewet_dersi.mp3"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "تىنىچ ئاھاڭ - 2026",
                artist = "Unknown",
                genre = "Instrumental",
                folderPath = "/storage/emulated/0/Music"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "دعوة إلى الخير - محاضرة",
                genre = "Podcast"
            )
        )

        // Preserve pure Nasheeds and voice Dawah tracks even when downloaded with Pop/Folk/Classical/Soundtrack tags or no literal 'nasheed'/'dawah' keywords
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "خائىنلار",
                artist = "ئىگىسى نامەلۇم نەشىد",
                genre = "Pop",
                displayName = "xainlar.mp3",
                folderPath = "/storage/emulated/0/Music/Telegram"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "سەۋر قىلىش ھەققىدە",
                artist = "ئۇستاز",
                genre = "Classical",
                displayName = "sewr_qilish.mp3",
                folderPath = "/storage/emulated/0/Download"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "مۇسۇلمان رەھبەرلەر",
                artist = "نامەلۇم",
                genre = "Soundtrack",
                displayName = "musulmon_rahbarlar.mp3"
            )
        )
        assertFalse(
            filter.isExcludedMusicTrack(
                title = "ناخشا-مۇزىكىنىڭ ھۆكمى",
                artist = "ئۇستاز",
                genre = "Speech"
            )
        )
    }

    @Test
    fun `sort option resolves persisted names safely`() {
        assertEquals(
            com.example.domain.model.SortOption.TITLE,
            com.example.domain.model.SortOption.fromName("TITLE")
        )
        assertEquals(
            com.example.domain.model.SortOption.DATE_ADDED,
            com.example.domain.model.SortOption.fromName("DATE_ADDED")
        )
        assertEquals(
            com.example.domain.model.SortOption.DURATION,
            com.example.domain.model.SortOption.fromName("DURATION")
        )
        assertEquals(
            com.example.domain.model.SortOption.TITLE,
            com.example.domain.model.SortOption.fromName("UNKNOWN")
        )
    }

    @Test
    fun `audio processor handles incomplete trailing pcm frame safely without buffer underflow`() {
        val processor = KarlukAudioProcessor()
        val format = androidx.media3.common.audio.AudioProcessor.AudioFormat(
            44100,
            2,
            androidx.media3.common.C.ENCODING_PCM_16BIT
        )
        processor.configure(format)
        processor.flush()

        // 2 bytes is less than 1 full stereo 16-bit frame (4 bytes)
        val tinyBuf = java.nio.ByteBuffer.allocateDirect(2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        tinyBuf.putShort(1234.toShort())
        tinyBuf.flip()

        processor.queueInput(tinyBuf)
        val out = processor.output
        assertEquals(2, out.remaining())
    }

    @Test
    fun `user settings defaults include standard fontScale and glassOpacity`() {
        val defaults = com.example.domain.model.UserSettings()
        assertEquals(1.0f, defaults.fontScale, 0.001f)
        assertEquals(0.14f, defaults.glassOpacity, 0.001f)
    }

    @Test
    fun `resolveGlassAlphaSpec scales smoothly from ultra-clear 0f to frosted 0_85f`() {
        val darkClear = com.example.core.designsystem.resolveGlassAlphaSpec(0.00f, isLight = false)
        assertEquals(0.00f, darkClear.clampedOpacity, 0.001f)
        assertEquals(0.01f, darkClear.surfaceAlpha, 0.001f)
        assertEquals(0.06f, darkClear.navBarAlpha, 0.001f)
        assertTrue(darkClear.borderAlpha >= 0.35f)
        assertTrue(darkClear.scrimMidAlpha <= 0.16f)

        val darkFrosted = com.example.core.designsystem.resolveGlassAlphaSpec(0.85f, isLight = false)
        assertEquals(0.85f, darkFrosted.clampedOpacity, 0.001f)
        assertTrue(darkFrosted.surfaceAlpha >= 0.80f)
        assertTrue(darkFrosted.navBarAlpha >= 0.88f)
        assertTrue(darkFrosted.scrimBottomAlpha >= 0.60f)

        val lightClear = com.example.core.designsystem.resolveGlassAlphaSpec(-0.5f, isLight = true)
        assertEquals(0.00f, lightClear.clampedOpacity, 0.001f)
        assertEquals(0.03f, lightClear.surfaceAlpha, 0.001f)
        assertEquals(0.08f, lightClear.navBarAlpha, 0.001f)
        assertTrue(lightClear.borderAlpha >= 0.30f)
    }

    @Test
    fun `halal audio filter agent strictly blocks beatbox dj instruments and songs without blocking nasheeds or audio dawah`() {
        val agent = com.example.data.media.HalalAudioFilterAgent

        // Beatbox variants MUST always be blocked (even if labeled vocal or nasheed)
        val beatbox1 = agent.evaluate(title = "Vocal Beatbox Freestyle", displayName = "beatbox_2026.mp3")
        assertTrue(beatbox1.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.BLOCKED_BEATBOX, beatbox1.category)

        val beatboxUg1 = agent.evaluate(title = "يېڭى بىبوكىس ئاۋازى")
        assertTrue(beatboxUg1.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.BLOCKED_BEATBOX, beatboxUg1.category)

        val beatboxUg2 = agent.evaluate(title = "نەشىد بىتبوكىس نۇسخىسى")
        assertTrue(beatboxUg2.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.BLOCKED_BEATBOX, beatboxUg2.category)

        val beatboxAr = agent.evaluate(title = "عرض بيتبوكس بدون موسيقى")
        assertTrue(beatboxAr.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.BLOCKED_BEATBOX, beatboxAr.category)

        // DJ / Remix / Musical Instruments / Songs MUST be blocked
        assertTrue(agent.evaluate(title = "Nasheed DJ Remix 2026").isBlocked)
        assertTrue(agent.evaluate(title = "راۋاب ۋە دۇتتار مۇزىكىسى").isBlocked)
        assertTrue(agent.evaluate(title = "Pop Love Song Karaoke").isBlocked)
        assertTrue(agent.evaluate(title = "گۈزەل ناخشا 2026").isBlocked)

        // Pure vocal Nasheeds, Quran & Spoken Audio Dawah MUST NOT be false-positively blocked
        val audioDawah1 = agent.evaluate(
            title = "مۇزىكا ۋە ناخشىنىڭ شەرئىي ھۆكمى - ئاۋازلىق دەۋەت",
            artist = "ئۇستاز",
            genre = "Speech"
        )
        assertFalse("Spoken audio dawah discussing music ruling must never be blocked", audioDawah1.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.ALLOWED_DAWAH, audioDawah1.category)

        val audioDawah2 = agent.evaluate(
            title = "دۇتتار ۋە چالغۇ ھەققىدە دەرس",
            artist = "شەيخ"
        )
        assertFalse("Islamic lecture discussing instruments must never be blocked", audioDawah2.isBlocked)

        val pureNasheed = agent.evaluate(
            title = "گۈزەل ئۇيغۇرچە نەشىد - مۇزىكىسىز",
            artist = "قارىم"
        )
        assertFalse("Pure vocal Nasheed must never be blocked", pureNasheed.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.ALLOWED_NASHEED, pureNasheed.category)

        val quran = agent.evaluate(title = "سۈرە يا-سىن تىلاۋەت", artist = "قارى")
        assertFalse("Quran recitation must never be blocked", quran.isBlocked)
        assertEquals(com.example.data.media.HalalFilterCategory.ALLOWED_QURAN, quran.category)
    }

    @Test
    fun `external metadata helper prioritizes custom background localized unknown artist and detects changes`() {
        val helper = com.example.playback.external.ExternalMediaMetadataHelper
        val songWithBoth = com.example.domain.model.Song(
            id = 99L,
            title = "لله زفوا بالدماء",
            artist = "Unknown Artist",
            album = "<unknown>",
            duration = 187_000L,
            uri = "file:///storage/emulated/0/Music/nasheed.mp3",
            mimeType = "audio/mpeg",
            formatLabel = "MP3",
            artworkUri = "file:///cache/embedded.jpg",
            fileSize = 4_200_000L,
            dateAdded = 1700000000L,
            trackNumber = null,
            genre = null,
            folderPath = "/Music",
            folderName = "Music",
            isFavorite = false,
            customBackgroundUri = "file:///files/song_backgrounds/song_99_123.jpg"
        )

        assertEquals(
            "file:///files/song_backgrounds/song_99_123.jpg",
            helper.resolveEffectiveArtworkUri(songWithBoth)
        )
        assertEquals(
            "ئىگىسى نامەلۇم نەشىد",
            helper.resolveDisplayArtist(songWithBoth.artist, "ئىگىسى نامەلۇم نەشىد")
        )
        assertEquals(
            "نامەلۇم توپلام",
            helper.resolveDisplayAlbum(songWithBoth.album, "نامەلۇم توپلام")
        )

        val fallbackSong = songWithBoth.copy(customBackgroundUri = null)
        assertEquals("file:///cache/embedded.jpg", helper.resolveEffectiveArtworkUri(fallbackSong))

        val sigOriginal = helper.buildMetadataSignature(songWithBoth, AppLanguage.UYGHUR)
        val sigRenamed = helper.buildMetadataSignature(songWithBoth.copy(title = "يېڭى ئىسىم"), AppLanguage.UYGHUR)
        val sigFav = helper.buildMetadataSignature(songWithBoth.copy(isFavorite = true), AppLanguage.UYGHUR)
        val sigLang = helper.buildMetadataSignature(songWithBoth, AppLanguage.ARABIC)
        assertTrue(sigOriginal != sigRenamed)
        assertTrue(sigOriginal != sigFav)
        assertTrue(sigOriginal != sigLang)
    }

    @Test
    fun `external metadata helper resolves external card background uri in exact priority order`() {
        val helper = com.example.playback.external.ExternalMediaMetadataHelper
        val songWithAll = com.example.domain.model.Song(
            id = 10L,
            title = "Nasheed",
            artist = "Artist",
            album = "Album",
            duration = 120_000L,
            uri = "file:///music/n.mp3",
            mimeType = "audio/mpeg",
            formatLabel = "MP3",
            artworkUri = "file:///cache/embedded.jpg",
            fileSize = 1000L,
            dateAdded = 1000L,
            trackNumber = null,
            genre = null,
            folderPath = "/Music",
            folderName = "Music",
            customBackgroundUri = "file:///files/song_bg.jpg"
        )
        val settingsWithGlobalBg = com.example.domain.model.UserSettings(
            customBackgroundUri = "file:///files/global_bg.jpg"
        )

        // 1. Nasheed's own user-picked custom background takes top priority
        assertEquals(
            "file:///files/song_bg.jpg",
            helper.resolveExternalBackgroundUri(songWithAll, settingsWithGlobalBg)
        )

        // 2. Falls back to Nasheed's original embedded/MediaStore cover
        val embeddedOnly = songWithAll.copy(customBackgroundUri = null)
        assertEquals(
            "file:///cache/embedded.jpg",
            helper.resolveExternalBackgroundUri(embeddedOnly, settingsWithGlobalBg)
        )

        // 3. Falls back to user's global custom background if track has no artwork
        val noSongArt = embeddedOnly.copy(artworkUri = null)
        assertEquals(
            "file:///files/global_bg.jpg",
            helper.resolveExternalBackgroundUri(noSongArt, settingsWithGlobalBg)
        )

        // 4. Returns null when no custom or embedded cover exists (uses app theme gradient)
        assertNull(
            helper.resolveExternalBackgroundUri(noSongArt, com.example.domain.model.UserSettings())
        )
    }

    @Test
    fun `remote views layouts contain only valid RemoteView tags and no cross-process attr references`() {
        val allowedTags = setOf(
            "FrameLayout",
            "RelativeLayout",
            "LinearLayout",
            "ImageView",
            "ImageButton",
            "TextView",
            "Chronometer",
            "ProgressBar"
        )
        val layoutNames = listOf(
            "widget_karluk_player.xml",
            "notification_karluk_compact.xml",
            "notification_karluk_expanded.xml"
        )
        val candidateDirs = listOf(
            java.io.File("src/main/res/layout"),
            java.io.File("app/src/main/res/layout")
        )
        val layoutDir = candidateDirs.firstOrNull { it.isDirectory }
        assertNotNull("Could not locate res/layout directory", layoutDir)

        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance()
        layoutNames.forEach { fileName ->
            val xmlFile = java.io.File(layoutDir, fileName)
            assertTrue("Missing layout file $fileName", xmlFile.exists())
            val raw = xmlFile.readText()
            assertFalse("$fileName must not contain ?android:attr/", raw.contains("?android:attr/"))
            assertFalse("$fileName must not contain ?attr/", raw.contains("?attr/"))
            assertFalse("$fileName must not use API 26 paddingHorizontal", raw.contains("paddingHorizontal"))
            assertFalse("$fileName must not use API 26 paddingVertical", raw.contains("paddingVertical"))
            assertFalse("$fileName must not use API 26 layout_marginHorizontal", raw.contains("layout_marginHorizontal"))

            val doc = factory.newDocumentBuilder().parse(xmlFile)
            val allElements = doc.getElementsByTagName("*")
            for (i in 0 until allElements.length) {
                val tag = allElements.item(i).nodeName
                assertTrue(
                    "Disallowed RemoteViews tag <$tag> in $fileName",
                    tag in allowedTags
                )
            }
        }

        val drawableDir = java.io.File(layoutDir!!.parentFile, "drawable")
        assertTrue("Missing res/drawable directory", drawableDir.isDirectory)
        val widgetAnimDrawables = listOf(
            "widget_sparrow_spectrum_anim.xml",
            "widget_sparrow_spectrum_paused.xml",
            "widget_horseman_anim.xml",
            "widget_horseman_paused.xml",
            "widget_progress_road.xml"
        ) + (0..9).map { "widget_sparrow_spectrum_frame_$it.xml" } +
            (0..7).map { "widget_horseman_frame_$it.xml" }

        widgetAnimDrawables.forEach { drawableName ->
            val drawableFile = java.io.File(drawableDir, drawableName)
            assertTrue("Missing widget animation drawable $drawableName", drawableFile.exists())
            val raw = drawableFile.readText()
            assertFalse("$drawableName must not contain ?attr/", raw.contains("?attr/"))
            assertFalse("$drawableName must not contain ?android:attr/", raw.contains("?android:attr/"))
        }
    }
}
