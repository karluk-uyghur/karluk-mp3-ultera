# Karluk MP3 Pro v2.0.0

**Karluk MP3 Pro** (`com.aistudio.karlukmp3pro.zfrklk`, `versionCode = 6`) is an offline-first Android Nasheed & speech audio player crafted in **Kotlin**, **Jetpack Compose (Material 3)**, **Media3 ExoPlayer**, **Room (v6)**, and **DataStore**, supporting **Android 7.0+ (`minSdk = 24`, `targetSdk = 36`)**.

---

## Key Capabilities (v2.0.0)

- **Adaptive 5-Tab Navigation Shell**
  - Clean 5-destination architecture: **Home**, **Library**, **Favorites**, **Add Files**, and **Settings**.
  - Uses `HorizontalPager` with custom Compose `Canvas` cultural icons (`UyghurCulturalNavIcon`), automatically switching between bottom `NavigationBar` on phones and side `NavigationRail` on wide screens (`>= 680.dp`), paired with a persistent glassmorphic `MiniPlayerBar`.
- **Real-Time Media3 Audio & Dual-Layer DSP Engine (`KarlukAudioProcessor` & `AudioEffectsManager`)**
  - Supports 29+ audio extensions (`MP3`, `FLAC`, `OPUS`, `AAC`, `M4A`, `WAV`, `OGG`, `AMR`, `WMA`, `ALAC`, `APE`, etc.).
  - Zero-allocation **512-point Radix-2 Cooley-Tukey FFT** driving a 16-band logarithmic spectrum (`55 Hz – 11.5 kHz`).
  - Hardware `Equalizer` / `BassBoost` / `Virtualizer` / `LoudnessEnhancer` with automatic **32-bit software Biquad IIR + Mid/Side Stereo Widener + soft `tanh` limiter** fallback, 11 EQ presets, and L/R stereo balance.
- **Cultural Motion Art & Home Screen Widget (`KarlukPlayerWidgetProvider`)**
  - In-app `SpectrumVisualizerCanvas` with a flying/perched Eurasian sparrow (`قۇشقاچ`) and interactive `HorsemanProgressBar` (`چەۋەنداز`) with galloping/paused sword states.
  - Resizable Home Screen Widget (`widget_karluk_player.xml`) powered by GPU `RenderThread` `AnimatedVectorDrawable`s, authoritative `KarlukPlaybackService.liveSnapshot` synchronization, `partiallyUpdateAppWidget` diffing, and LRU-cached artwork/backgrounds.
  - Background media control uses Media3's standard OS `DefaultMediaNotificationProvider` notification so the Home Screen Widget serves as the dedicated Karluk external card.
  - Full-bleed adaptive & legacy launcher icons (`ic_launcher`, `ic_launcher_round`) with black borders removed so only the pure Karluk gold-and-cyan emblem renders cleanly across MIUI/HyperOS squircle, Pixel circle, and square launchers.
- **Sharia-Compliant Audio Filter (`HalalAudioFilterAgent`)**
  - Analyzes track metadata across Uyghur, Arabic, Turkish, and English to isolate music, DJ remixes, beatbox, karaoke, and instrumental tracks into the dedicated **Filtered Music (`مۇزىكىلار`)** screen (`FilteredMusicScreen`) while protecting pure Nasheeds, Quran recitations, and spoken Dawah/lectures—with one-tap permanent user approval.
- **Library, Synced Lyrics, Theme Studio & Sharing**
  - 6-subtab Library (**All Nasheeds** with A–Z + ratio fast-scroller, **Albums**, **Artists**, **Folders**, **Playlists**, **Recent**), multi-select batch actions, `.lrc` synced lyrics (`LrcParser`), per-song custom backgrounds via Android Photo Picker, and direct Telegram / Plus Messenger / iMe / Nekogram client sharing (`ShareUtils`).
  - **Theme Studio**: 4 atmospheres (`Deep Navy`, `Midnight Violet`, `Royal Ocean`, `Silver Frost`), 4 accent palettes, HSV custom text color picker with contrast readout, font scaling (`85%`–`140%`), glass opacity (`0%`–`85%`), Reduced Motion, Low Power Mode, and 4 bundled-font locales (`ug` RTL, `ar` RTL, `tr` LTR, `en` LTR).
- **Zero-Network Privacy, Resilience & Data Sovereignty**
  - Zero startup network calls, zero ads, zero analytics/telemetry SDKs, and manual-only update checks (`https://t.me/s/aplirim2026`).
  - Self-healing Room v6 database (`SelfHealingOpenHelper`), PII-redacting rotating `KarlukLocalLogger` (`128 KB` cap), and `KarlukCryptoVault` (Android Keystore `AES-256-GCM`) + `DataSovereigntyManager` (JSON, Markdown, SQLite backup/restore & Clean Wipe). *(Note: `AppRoute.DataSovereignty` is registered in `KarlukNavHost`, pending a menu entry in `SettingsScreen`.)*

---

## Project Structure

- `app/src/main/java/com/example/` — Application container (`KarlukMp3ProApp`, `MainActivity`), UI screens (`feature/`), design system & cultural Canvas components (`core/designsystem/`), Navigation Compose (`core/navigation/`), security & logging (`core/security/`, `core/common/`), Room/DataStore/Media/Filter/Backup repositories (`data/`), Media3 service & DSP (`playback/`), and Home Screen Widget (`widget/`). *(49 Kotlin files, 27,324 lines)*
- `app/src/main/res/` — Bundled local `.ttf` fonts (`Noto Sans Arabic`, `Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), `AnimatedVectorDrawable` widget frames, adaptive launcher icons, and localized strings (`values`, `values-ug`, `values-ar`, `values-tr`).
- `app/src/test/java/com/example/` — 5 test suites totaling 55 tests (21 JVM domain unit tests + 34 Robolectric UI/persistence/security tests).

---

## Build & Verification Commands

### Compile Debug APK
```bash
./gradlew :app:assembleDebug
```

### Run JVM Unit Tests
```bash
./gradlew :app:testDebugUnitTest --tests com.example.KarlukDomainUnitTest --tests com.example.ExampleUnitTest
```
