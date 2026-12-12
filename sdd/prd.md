# Product Requirements Document (PRD) — Karluk MP3 Pro v2.0.0

**Document Version**: 2.0.0  
**Application ID**: `com.aistudio.karlukmp3pro.zfrklk`  
**Release Target**: `v2.0.0` (`versionCode = 6`)

---

## 1. Executive Summary
**Karluk MP3 Pro** (`قارلۇق MP3`) is an offline-first, privacy-respecting Android Nasheed audio player and Uyghur heritage companion featuring Yusuf Khass Hajib's *Qutadghu Bilik* (**ئۇيغۇرلارنىڭ داستانى** — Uyghur Epic). Version **2.0.0** delivers a clean focused Home screen (Nasheed player + 5-second rotating *Qutadghu Bilik* excerpts), a pure Nasheeds library separated from books, five distinct Uyghur national/cultural bottom navigation icons alongside the centered glowing **Id Kah (`ھېيتگاھ`)** emblem, political and statecraft (*سىياسىي ۋە دۆلەتچىلىك*) coverage in *Qutadghu Bilik*, unified appearance propagation (font scale, background, text color) across Id Kah and Chapter Reader, auto-scrolling **About Karluk**, a dedicated **App Update Center** screen, a strengthened Sharia-compliant **Halal Audio Filter Agent** (blocking music, songs, instruments, DJ, and beatbox while preserving Nasheeds, Quran, and spoken audio Dawah), fast lazy cold startup, and full **Data Sovereignty** (JSON/Markdown/SQLite export & restore, AES-256-GCM encryption at rest, and zero-overwrite Clean Uninstall).

---

## 2. Target Audience & Personas
- **Daily Nasheed Listener (Uyghur RTL Primary)**: Expects fast startup, zero-lag offline playback across MP3, OPUS, AAC, M4A, FLAC, WAV, and OGG, real-time audio spectrum response, dedicated Sharia filtering against DJ/beatbox/music/instruments without blocking Nasheeds or spoken audio Dawah, and intuitive RTL navigation.
- **Uyghur Heritage & Statecraft Reader**: Explores Yusuf Khass Hajib's *Qutadghu Bilik* (**ئۇيغۇرلارنىڭ داستانى**) — including moral wisdom, justice, family education, and political/statecraft governance (*سىياسىي ۋە دۆلەتچىلىك*) — offline without distractions, with full custom font, background, and text color synchronization inside Id Kah.
- **Privacy & Data Sovereignty User**: Demands zero background network connections, zero telemetry/tracking, zero Chinese SDKs/APIs/models, full local asset independence, AES-256-GCM encryption at rest, open-format backup/restore (JSON, Markdown, SQLite), and Clean Uninstall shredding.

---

## 3. Core Requirements (v2.0.0)

### 3.1 Functional Requirements
1. **Qutadghu Bilik Uyghur Epic Designation & Statecraft Content**:
   - Consistently designates *Qutadghu Bilik* as **ئۇيغۇرلارنىڭ داستانى** (Uyghur Epic; localized across UG/EN/TR/AR) and never labels it as a philosophical work/novel.
   - Integrates political and statecraft governance (`MoralPillar.POLITICS_STATECRAFT` / *سىياسىي ۋە دۆلەتچىلىك*) across all 3 works (58 sections) with filter chips in Id Kah and Qutadghu Library.
2. **Focused Home Dashboard & 5-Second Excerpt Rotation**:
   - Displays exclusively the **Nasheed Hero Player Card** and the **Qutadghu Bilik Excerpts Carousel** (omitting quick-access grids and recently played/favorites strips).
   - Auto-rotates excerpts smoothly every **5 seconds (`5_000L` ms)** with pause/resume, prev/next, Reduced Motion awareness, and full theme/text-color/background adherence.
3. **Pure Nasheeds Tab (`نەشىدلەر`)**:
   - Removes the Books/Library mode switcher from `LibraryScreen` so the Nasheeds list is strictly dedicated to Nasheeds; all *Qutadghu Bilik* works live cleanly under the centered **Id Kah (`ھېيتگاھ`)** tab and Home excerpts card.
4. **Distinct Uyghur National/Cultural Bottom Navigation Icons**:
   - Custom Compose Canvas icons for **Home** (Uyghur pointed-arch sanctuary portal), **Nasheeds** (crescent & pure vocal waves inside an Uyghur arch — strictly zero musical instruments), **Id Kah** (centered glowing gold-blue Mosque facade), **Favorites** (Uyghur tulip/pomegranate heart with Atlas diamond), **Add** (8-point Karluk Rub-el-Hizb star with plus), and **Settings** (8-petal Uyghur girih rosette wheel).
5. **Unified Appearance Inside Id Kah (`ھېيتگاھ`)**:
   - App-wide font scale (`0.85f`–`1.40f`), custom gallery/theme background, glass opacity, and text color (preset or custom color wheel) apply dynamically across Id Kah, Qutadghu Library, Book Detail, and Chapter Reader.
6. **Auto-Scrolling About Screen & Dedicated App Update Center**:
   - **About Karluk (`قارلۇق ھەققىدە`)** automatically scrolls smoothly upward on open (pauses on user touch/drag, toggleable via top-bar control, respects Reduced Motion) and omits all update controls.
   - **App Update Center (`AppRoute.AppUpdate`)** provides a dedicated update destination opened from Settings (`settings_updates_row`) with zero automatic background networking and explicit Telegram / Plus Messenger channel actions.
7. **Post-Intro Permission Prompt Preservation**:
   - Preserves the `Splash -> Onboarding` audio/notification permission prompt flow for first-time and unpermitted launches.
8. **Halal Audio Filter Agent (`HalalAudioFilterAgent`)**:
   - Strictly blocks music, songs, musical instruments, DJ remixes, EDM, karaoke, instrumental tracks, and beatbox (`beatbox`, `بىتبوكىس`, `بىبوكىس`, `بيتبوكس`, `bitboks`) while protecting pure vocal Nasheeds, Quran recitations, and spoken audio Dawah (`ئاۋازلىق دەۋەت`, even when discussing Islamic rulings on music/instruments).
9. **Data Sovereignty, Encryption at Rest & Clean Uninstall**:
   - **Open-Format Export/Import**: Users can export/import personal settings, bookmarks, playlists, favorites, and search history in **JSON**, **Markdown** (export), and **SQLite (`.db`)** via Android SAF (`CreateDocument` / `OpenDocument`) with zero extra storage permissions.
   - **AES-256-GCM Encryption at Rest (`KarlukCryptoVault`)**: Protects sensitive local snapshots via Android Keystore AES-256-GCM with authenticated integrity checks and path confinement.
   - **Clean Uninstall / Wipe**: Zero-overwrites encrypted vault files, deletes Keystore master key, clears Room history/search/trash, DataStore progress, artwork cache, and local logs while keeping external user audio files intact.

### 3.2 Non-Functional, Security & Compliance Requirements
- **Fast Startup & Smooth Responsiveness**: Lazy thread-safe dependency initialization in `AppContainer` with zero eager DB/disk/network work in `Application.onCreate()`.
- **Zero Background Network & Zero Chinese Tech/Endpoints**: Zero automatic HTTP calls on startup/idle; zero Chinese APIs, SDKs, CDNs, AI models, ads, or telemetry.
- **Google Play Creator Program Compliance**: Minimal manifest permissions, Photo Picker & SAF, minimum `48.dp` touch targets, `enableEdgeToEdge()`, and full RTL mirroring for Uyghur & Arabic.
