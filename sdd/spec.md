# System & Technical Specification (SPEC) — Karluk MP3 Pro v2.0.0

**Version**: 2.0.0 (`versionCode = 6`)  
**Tech Stack**: Kotlin, Jetpack Compose, Material Design 3, Media3 ExoPlayer, Room SQLite, Jetpack DataStore, Android Keystore (AES-256-GCM), Navigation Compose (`@Serializable`)

---

## 1. System Architecture

```text
+------------------------------------------------------------------------+
|               UI Layer (Jetpack Compose + Material 3)                  |
|  Splash -> Onboarding (Permissions) -> 6-Tab MainPager                 |
|  (Home | Nasheeds | Id Kah | Favorites | Add | Settings)               |
|  + NowPlaying | Qutadghu Reader | ThemeStudio | AppUpdate |            |
|    DataSovereignty | About (Auto-Scroll)                               |
+-----------------------------------+------------------------------------+
                                    | StateFlow & Events
                                    v
+------------------------------------------------------------------------+
|        Lazy AppContainer & MainViewModel (Fast Cold Startup)           |
|  PlaybackController + AudioEffectsManager + HalalAudioFilterAgent      |
+------------------+--------------------------------+--------------------+
                   |                                |
                   v                                v
+----------------------------------+  +----------------------------------+
|     Offline Data Layer           |  |  Sovereignty & Security Layer    |
|  Room (Songs/Playlists/Trash)    |  |  KarlukCryptoVault (AES-256-GCM) |
|  DataStore + LocaleMirror Prefs  |  |  DataSovereigntyManager          |
|  QutadghuBilikRepository (58ch   |  |   (JSON / Markdown / SQLite SAF) |
|   incl. POLITICS_STATECRAFT)     |  |  KarlukLocalLogger (Redacted)    |
+----------------------------------+  +----------------------------------+
```

---

## 2. Navigation & Top-Level Layout Specification

### 2.1 Six-Tab Center-Anchored Uyghur Cultural Navigation Shell
| Page Index | Route Key / Tab ID | Label (Uyghur) | Custom Compose Canvas Cultural Icon |
|---|---|---|---|
| `0` | `nav_home` | باش بەت | Uyghur pointed-arch courtyard portal (`UyghurNavIconType.HOME`) |
| `1` | `nav_library` | نەشىدلەر | Crescent & pure vocal waves in Uyghur arch — zero instruments (`UyghurNavIconType.NASHEEDS`) |
| `2` | `nav_idkah` | **ھېيتگاھ** | **Glowing Gold-Blue Id Kah Mosque Emblem (`IdKahMosqueEmblem`)** |
| `3` | `nav_favorites` | ياقتۇرغانلار | Uyghur tulip/pomegranate heart with Atlas diamond (`UyghurNavIconType.FAVORITES`) |
| `4` | `nav_add_files` | قوشۇش | 8-point Karluk Rub-el-Hizb star with centered plus (`UyghurNavIconType.ADD`) |
| `5` | `nav_settings` | تەڭشەكلەر | 8-petal Uyghur girih rosette wheel (`UyghurNavIconType.SETTINGS`) |

- `Splash -> Onboarding` enforces audio & notification permission prompts whenever `!onboardingCompleted || (!hasAudioPermission && safFolders.isEmpty())`.
- Phone (`maxWidth < 680.dp`) renders a frosted M3 `NavigationBar`; Tablet/Expanded (`maxWidth >= 680.dp`) renders `NavigationRail`, both using identical cultural Canvas icons and `48.dp` minimum touch targets.

---

## 3. Feature Specifications

### 3.1 Focused Home Dashboard & 5-Second Qutadghu Carousel
- `HomeDashboardScreen` displays strictly the brand header, **Nasheed Hero Player Card**, and **Qutadghu Bilik Excerpts Carousel** (no quick-access tiles grid, no recently played list).
- Carousel auto-advances every **`5_000L` ms** when `!carouselPaused && !tokens.reducedMotion && !tokens.lowPowerMode`, with Prev/Next/Pause buttons and full custom text color & background propagation.

### 3.2 Pure Nasheeds Library (`LibraryScreen`)
- Exposes exclusively Nasheed browsing (All Nasheeds, Albums, Artists, Folders, Playlists, Recent, Format filters, Sort options, Multi-Select, and Filtered Music inspection).
- Contains zero Qutadghu Books mode switcher; books are accessed exclusively through **Id Kah (`ھېيتگاھ`)** and Home excerpts.

### 3.3 Id Kah & Qutadghu Bilik (*ئۇيغۇرلارنىڭ داستانى*) + Appearance Sync
- Consistently labels *Qutadghu Bilik* as **ئۇيغۇرلارنىڭ داستانى** (Uyghur Epic) across all 4 locales and all 58 sections across 3 works.
- Adds `MoralPillar.POLITICS_STATECRAFT` (*سىياسىي ۋە دۆلەتچىلىك*) and `QutadghuBilikRepository.getStatecraftSections()` highlighting governance, law, diplomacy, and leadership chapters across all 3 works.
- `KarlukDesignTokens` exposes `hasCustomTextColor` and `fontScale`; `IdKahWisdomScreen`, `QutadghuComponents`, `QutadghuLibraryContent`, `BookDetailScreen`, and `ChapterReaderScreen` dynamically honor user font scaling, custom gallery/theme backgrounds, glass transparency, and custom text colors.

### 3.4 About Karluk Auto-Scroll & Dedicated App Update Center
- `AboutScreen` (`AppRoute.About`) smoothly auto-scrolls upward (`scrollBy(1.15f)` per 16ms frame after 500ms settle) on open, pauses cleanly on drag or top-bar toggle (`about_autoscroll_toggle_btn`) or Reduced Motion, and contains zero update controls.
- `AppUpdateScreen` (`AppRoute.AppUpdate`) opened from Settings' `settings_updates_row` handles manual version verification (`app_update_check_btn`) and Telegram / Plus Messenger channel launch (`app_update_download_btn`) with zero automatic background network traffic.

### 3.5 Halal Audio Filter Agent (`HalalAudioFilterAgent`)
- Dedicated rule-based classification agent returning `HalalFilterDecision(isBlocked, category, matchedToken)`:
  - **Strict Blockers**: Beatbox variants (`beatbox`, `بىتبوكىس`, `بىبوكىس`, `بيتبوكس`, `bitboks`), DJ/Remix/EDM/Club, Karaoke/Instrumental/Backing Track, musical instruments, and explicit music/song titles across UG/AR/TR/EN.
  - **Protection Shield**: Protects pure vocal Nasheeds (`نەشىد`, `ناشىد`, `نشيد`, `nasheed`, `ilahi`, `مۇزىكىسىز`), Quran recitations (`قۇرئان`, `تىلاۋەت`, `سۈرە`), and spoken audio Dawah/lectures (`ئاۋازلىق دەۋەت`, `دەۋەت`, `دەرس`, `خۇتبە`, `پەتىۋا`, `ئۇستاز`) so lectures discussing rulings on music/instruments are never false-positively blocked.

### 3.6 Data Sovereignty, Encryption at Rest & Clean Uninstall
- **`KarlukCryptoVault`**: AES-256-GCM authenticated encryption (`AndroidKeyStore` alias `karluk_vault_aes256_gcm_v1`, 12-byte IV, 128-bit GCM tag, canonical path confinement, and zero-overwrite file shredding + key deletion).
- **`DataSovereigntyManager`**:
  - **JSON Export/Import**: Full portable schema (`karluk_mp3_pro_sovereignty_v1`), bounded import (`<= 5 MB`), range clamping, and automatic vault sync.
  - **Markdown Export**: Clean human-readable portable document of preferences, Qutadghu progress, favorites, playlists, and search history.
  - **SQLite Export/Import**: WAL checkpoint (`PRAGMA wal_checkpoint(FULL)`) before export; strict 16-byte `"SQLite format 3\u0000"` header verification and `<= 50 MB` size cap on import.
  - **Clean Uninstall Wipe**: Zero-shreds encrypted vault, deletes Keystore key, clears Room history/search/trash, DataStore progress, artwork cache, custom backgrounds, and local logs without touching external user audio files.

---

## 4. Security, Privacy & SBOM Guarantees
- **Manifest Permissions**: Strictly minimal (`READ_MEDIA_AUDIO` / maxSdk32 `READ_EXTERNAL_STORAGE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `WAKE_LOCK`, `INTERNET` strictly for user-initiated manual update checks). SAF export/import requires zero extra permissions.
- **Fast Startup**: `KarlukMp3ProApp` performs zero eager DB/disk/network work in `onCreate()`; `AppContainer` initializes components lazily on demand.
- **Pinned Dependencies & Integrity**: Managed via `gradle/libs.versions.toml` with zero Play-blocked SDKs, zero Chinese endpoints, and automated CycloneDX-Lite SBOM generation.
