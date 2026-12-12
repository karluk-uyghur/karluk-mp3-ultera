# Karluk MP3 Pro v2.0.0

**Karluk MP3 Pro** (`com.aistudio.karlukmp3pro.zfrklk`) is an offline-first Android Nasheed & speech audio player paired with a three-volume **Qutadghu Bilik** moral wisdom library, crafted in **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 / ExoPlayer**.

---

## Key Capabilities (v2.0.0)

- **Center Glowing Id Kah (`ھېيتگاھ`) Wisdom Sanctuary**
  - Centered gold-and-sky-blue **Id Kah Mosque** emblem in both handheld `NavigationBar` and tablet `NavigationRail`.
  - Dedicated moral advice view showcasing Yusuf Khass Hajib's *Qutadghu Bilik* pillars, daily reflections, bookmarks, and rapid Telegram / Plus Messenger sharing.
- **Animated Home Wisdom Carousel**
  - Rotating *Qutadghu Bilik* ethical counsel card on Home with previous/next/pause controls, direct Id Kah jump, and full chapter reader shortcut.
  - Respects *Reduced Motion* and *Low Power Mode* automatically.
- **Offline Nasheed Player & Real-Time PCM Spectrum**
  - Supports MP3, FLAC, OPUS, M4A, OGG, AAC, and WAV via Media3 `KarlukAudioProcessor` (16-band FFT/RMS live bars, 5-band parametric EQ, Bass Boost, Virtualizer, Loudness, Balance, and per-song custom backgrounds).
- **Theme Studio & Localization**
  - Glass transparency (`0%`–`85%`), font scaling (`85%`–`140%`), manual/custom text color selection, dark/light themes, and bundled local fonts (`Noto Sans Arabic`, `Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`) for crisp Uyghur RTL (`ug`), Arabic (`ar`), Turkish (`tr`), and English (`en`) rendering.
- **Zero-Network Privacy & Clean Wipe**
  - Zero background startup network requests, zero telemetry, zero ads, and zero cloud tracking.
  - Local structured JSON-line diagnostic logger (`KarlukLocalLogger`) in `filesDir/logs/` with automatic PII/token redaction and `128 KB` size cap.
  - One-tap **Clean Wipe** in Settings clears reading bookmarks, history, artwork cache, and diagnostic logs while leaving audio files untouched.

---

## Project Structure

- `app/src/main/java/com/example/` — Application container, UI (`feature/`), design system (`core/designsystem/`), navigation (`core/navigation/`), logger (`core/common/`), Room/DataStore repositories (`data/`), Media3 service & DSP (`playback/`).
- `app/src/main/res/` — Bundled `.ttf` fonts (`res/font/`), adaptive launcher icons, and localized string tables (`values`, `values-ug`, `values-ar`, `values-tr`).
- `sdd/` — Specification-Driven Development records (`prd.md`, `spec.md`, `adr.md`).
- `tests/` — Test case inventory (`test-cases.md`), runnable security/SBOM audit (`tests/security/`), category runners (`tests/unit/`, `tests/integration/`, `tests/e2e/`), and verified execution report (`test-report.md`).

---

## Build & Verification Commands

### Compile Debug APK
```bash
gradle :app:assembleDebug
```

### Run Security & SBOM Audit
```bash
python3 tests/security/security_and_sbom_audit.py --sbom-out tests/sbom-v2.0.0.json
```

### Run Offline Unit & Robolectric Tests
```bash
JAVA_TOOL_OPTIONS="-Duser.home=/home/appuser -Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7" \
  gradle :app:testDebugUnitTest
```
