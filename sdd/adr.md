# Architecture Decision Records (ADR) — Karluk MP3 Pro v2.0.0

## ADR-001: Six-Tab Uyghur Cultural Navigation Shell Centered on Id Kah
- **Status**: Accepted
- **Context**: The app needed a dedicated bottom-bar destination (`ھېيتگاھ`) for *Qutadghu Bilik* (**ئۇيغۇرلارنىڭ داستانى**) alongside five distinct Uyghur national/cultural icons for Home, Nasheeds, Favorites, Add, and Settings—while keeping Nasheeds strictly free of musical instrument imagery and removing the Books switcher from `LibraryScreen`.
- **Decision**: Render 5 bespoke Compose Canvas cultural motifs (`UyghurCulturalNavIcon`: pointed-arch portal, instrument-free crescent+vocal waves arch, Uyghur tulip heart, 8-point Karluk star, 8-petal girih rosette) framing the centered glowing `IdKahMosqueEmblem` across both `NavigationBar` and `NavigationRail`. Remove `libraryMode` / Books from `LibraryScreen`.
- **Consequences**: Strong cultural identity, zero instrument symbolism, clean separation of Nasheeds and Books, and consistent `48.dp` touch targets.

---

## ADR-002: Dedicated App Update Center & Auto-Scrolling About Screen
- **Status**: Accepted
- **Context**: Embedding update controls inside `AboutScreen` mixed informational credits with version management, and users requested automatic upward scrolling on `AboutScreen` plus a dedicated update location without background network calls.
- **Decision**: Isolate app updates into `AppRoute.AppUpdate` / `AppUpdateScreen` opened from Settings (`settings_updates_row`) with strictly manual checks and Telegram/Plus Messenger chooser. Convert `AboutScreen` into an auto-scrolling showcase (`scrollBy` with drag-pause, top-bar toggle, and Reduced Motion guard) free of update cards.
- **Consequences**: Zero unsolicited network activity, cleaner UX separation, and accessible auto-scroll control.

---

## ADR-003: Dedicated Sharia-Compliant Halal Audio Filter Agent
- **Status**: Accepted
- **Context**: Generic keyword blacklists risk either leaking beatbox/DJ/instrumental audio or false-positively blocking spoken audio Dawah (`ئاۋازلىق دەۋەت`) that discusses Islamic rulings on music.
- **Decision**: Introduce `HalalAudioFilterAgent` returning structured `HalalFilterDecision` categories. Enforce strict unconditional blocking for Beatbox (`beatbox`, `بىتبوكىس`, `بىبوكىس`, `بيتبوكس`, `bitboks`) and DJ/Remix markers while shielding pure vocal Nasheeds, Quran recitations, and spoken audio Dawah/lectures from music/instrument keyword false positives.
- **Consequences**: High Sharia compliance precision with zero false positives on Nasheeds, Quran, and audio Dawah.

---

## ADR-004: Data Sovereignty (JSON/Markdown/SQLite) & AES-256-GCM Encryption at Rest
- **Status**: Accepted
- **Context**: Users require complete ownership of their data across devices in open formats plus local encryption at rest and clean-uninstall shredding without granting broad storage permissions.
- **Decision**: Implement `KarlukCryptoVault` (Android Keystore AES-256-GCM authenticated encryption + zero-overwrite shredding) and `DataSovereigntyManager` using Android SAF (`CreateDocument`/`OpenDocument`) for JSON, Markdown, and WAL-checkpointed SQLite export/import with strict file-size and magic-header validation.
- **Consequences**: True vendor-free portability, verified encryption at rest, zero extra permissions, and verifiable clean-uninstall data destruction.

---

## ADR-005: Lazy Startup Initialization & Unified Appearance Tokens
- **Status**: Accepted
- **Context**: Eager initialization in `Application.onCreate()` slows cold start, and hardcoded accent colors inside Id Kah previously overrode user-selected custom text colors and backgrounds.
- **Decision**: Convert `AppContainer` dependencies to thread-safe `by lazy` properties with zero eager work in `KarlukMp3ProApp.onCreate()`. Expose `hasCustomTextColor` and `fontScale` on `KarlukDesignTokens` and consume them across Home, Id Kah, Qutadghu Library, Book Detail, and Chapter Reader.
- **Consequences**: Fast cold launch, smooth responsiveness, and 100% consistent visual customization everywhere in the app.
