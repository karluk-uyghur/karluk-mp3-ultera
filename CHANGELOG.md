# Changelog

All notable changes to **Karluk MP3 Pro** are documented in this file.

## [2.0.0] — Build 6 (2026-12-11)

### Added
- **Center Glowing Id Kah (`ھېيتگاھ`) Tab**: Centered gold-and-sky-blue `IdKahMosqueEmblem` navigation destination in `NavigationBar` and `NavigationRail`, opening the dedicated `IdKahWisdomScreen`.
- **Animated Home Wisdom Carousel**: Interactive *Qutadghu Bilik* counsel showcase on `HomeDashboardScreen` with animated transitions, prev/pause/next controls, counter badge, and quick Id Kah / Chapter Reader navigation.
- **Uyghur Cultural Geometric Accents**: Custom Compose `Canvas` emblems (`IdKahMosqueEmblem`, `UyghurArchDivider`) integrated across Home, Id Kah Wisdom, Splash, Onboarding, Empty States, and About screens.
- **Sanitized Local Structured Logger (`KarlukLocalLogger`)**: App-private JSON-line event logging with `128 KB` rotation, token/password/email/path redaction, and friendly Uyghur error mapping.
- **Settings Clean Wipe**: Confirmation-gated **Clean Wipe** row in Settings that clears bookmarks, reading pointer, cached artwork, playback resume state, history, and local diagnostic logs cleanly.
- **SDD & Verification Artifacts**: Added `sdd/prd.md`, `sdd/spec.md`, `sdd/adr.md`, `README.md`, `CHANGELOG.md`, runnable security/SBOM checks, `tests/test-cases.md`, and `tests/test-report.md`.

### Security & Privacy
- Eliminated automatic startup network update check (`MainViewModel.init`); update channels (`t.me/aplirim2026`) now open strictly on explicit manual tap in Telegram or Plus Messenger.
- Verified zero Chinese APIs/models/CDNs, zero telemetry/ad SDKs, 100% locally bundled fonts, and strict Play Creator Program permission compliance.

### Changed
- Bumped application version to **`2.0.0`** (`versionCode = 6`) across `app/build.gradle.kts`, `docs/version.json`, and documentation.
- Adjusted `LaunchRecreateState` Settings restore index to `5` to match the 6-tab centered Id Kah shell.

## [1.4.0] — Build 5
- Integrated *Qutadghu Bilik* 3-volume Moral Library (`58` ethical chapters, pillar filters, bookmarks, and quote sharing).
- Unified Theme Studio font size (`85%`–`140%`), glass transparency (`0%`–`85%`), and text color picker.
- Added Telegram + Plus Messenger client chooser dialogs for sharing and manual updates.
