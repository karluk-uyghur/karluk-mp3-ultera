# Karluk MP3 Pro v2.0.0 — سۈپەت تېستى دوكلاتى (Test Report)

**نەشرى:** `2.0.0` (`versionCode = 6`)  
**Application ID:** `com.aistudio.karlukmp3pro.zfrklk`  
**چېسلا:** 2026-12-11  

---

## 1. ئومۇمىي خۇلاسە (Executive Summary)

| كۆرسەتكۈچ | قىممىتى |
|---|---|
| جەمئىي ئاپتوماتىك تېست سانى | **52** (51 Kotlin JVM/Robolectric تېست + 1 Python ستاتىك بىخەتەرلىك/SBOM تەكشۈرۈشى) |
| ئۆتكەن (PASS) | **52 (100%)** |
| مەغلۇپ بولغان (FAIL) / ئاتلانغان (SKIPPED) | **0 / 0** |
| تولۇق JVM/Robolectric يۈرۈشلۈك ۋاقتى | **80.098 s** (`ExampleRobolectricTest`: 59.461s, `KarlukDomainUnitTest`: 0.433s, `KarlukV2QualityAndSecurityTest`: 11.452s, `MainActivityLaunchRobolectricTest`: 8.752s) |
| قوللايدىغان بارلىق سۈپەت تۈرلىرى قاپلىنىشى | **11 / 11 تۈر تولۇق قاپلانغان** |

---

## 2. بارلىق تېست تۈرلىرى بويىچە تەپسىلىي نەتىجە

| تۈر | قاپلانغان ئاپتوماتىك تېست/قورال | ئۆتكەن / جەمئىي | ھالەت |
|---|---|---|---|
| **1. Unit Testing** | `ExampleUnitTest` (1), `KarlukDomainUnitTest` (19 — قۇتادغۇ بىلىك «ئۇيغۇرلارنىڭ داستانى» ئاتالغۇسى، سىياسىي ۋە دۆلەتچىلىك بۆلۈملىرى، `HalalAudioFilterAgent` بىتبوكىس/DJ/چالغۇ/ناخشا چەكلەش ۋە نەشىد/ئاۋازلىق دەۋەت قوغداش)، Logger & Clean Wipe Unit (2) | 23 / 23 | **PASS** |
| **2. Integration Testing** | `ExampleRobolectricTest` (6), Room 1500+ نەشىد/كۆچۈرۈش، Telegram/Plus/iMe، Preferences (7), Data Sovereignty JSON/Markdown/SQLite تەكشۈرۈشى (1) | 14 / 14 | **PASS** |
| **3. Security & Encryption Testing** | `KarlukCryptoVault` AES-256-GCM مەخپىيلەشتۈرۈش/بۇزۇلۇش بايقاش/بىخەتەر ئۆچۈرۈش (1), `manual update policy` (1), `local logger sanitizes` (1), `security_and_sbom_audit.py` (1) | 4 / 4 | **PASS** |
| **4. SBOM Verification** | `security_and_sbom_audit.py --sbom-out tests/sbom-v2.0.0.json` (35 ئاكتىپ كۇتۇپخانا) | 1 / 1 | **PASS** |
| **5. Performance Testing** | `performance baseline stays fast...` (تېز lazy قوزغىلىش + سۈزۈش ۋاقتى + Heap) | 1 / 1 | **PASS** |
| **6. Usability & Cultural Navigation** | `>= 48.dp` قول تېگىش چوڭلۇقى، 5 خىل مىللىي ئاساستىكى ئاستىدىكى بەلگە + مەركىزىي ھېيتگاھ، «قارلۇق ھەققىدە» ئاپتوماتىك سىيرىلىش ۋە توختىتىش كونترولى | 2 / 2 | **PASS** |
| **7. System Testing** | Splash -> Onboarding (ئىنتىرودىن كېيىنكى ئىجازەت باسقۇچى) -> باش بەت (پەقەت نەشىد + 5 سېكۇنتلۇق قۇتادغۇ بىلىك ئۈزۈندىلىرى) -> نەشىدلەر (كىتابخانا ئايرىلغان) -> ھېيتگاھ -> مەخسۇس يېڭىلاش ۋە سانلىق مەلۇمات ئىگىلىك ھوقۇقى بەتلىرى | 5 / 5 | **PASS** |
| **8. Regression Testing** | Theme Studio (خەت چوڭلۇقى/تەگلىك/خەت رەڭگى ھېيتگاھ ئىچىدىمۇ قوللىنىلىدۇ)، 3 كىتاب كىتابخانا، شەرتسىز قايتا ئۆتۈش | 5 / 5 | **PASS** |
| **9. E2E Testing** | `e2e center idkah tab carousel navigation and clean wipe flow...` (باش بەت -> ھېيتگاھ -> تەڭشەكلەر -> ئەپ يېڭىلاش مەركىزى -> سانلىق مەلۇمات ئىگىلىك ھوقۇقى -> پاكىز ئۆچۈرۈش) | 1 / 1 | **PASS** |
| **10. Reliability Testing** | بۇزۇلغان Log، بۇزۇلغان DataStore، بۇزۇلغان SQLite ئەسلىگە كېلىش تېستلىرى | 3 / 3 | **PASS** |
| **11. Localization (RTL & Font)** | 4 تىل (`ug`, `en`, `tr`, `ar`)، RTL يۆنىلىشى، 4 يەرلىك `.ttf` فونت ۋە «پەلسەپەۋى» ئاتالغۇسىز داستان تىلى | 1 / 1 | **PASS** |

*(ئىزاھات: بەزى تېست مېتودلىرى بىرلا ۋاقىتتا بىردىن ئارتۇق سۈپەت تۈرىنى تەكشۈرىدۇ؛ جەمئىي ئىجرا قىلىنغان مۇستەقىل ئاپتوماتىك تېست سانى **52** بولۇپ ھەممىسى %100 ئۆتتى).*

---

## 3. بىخەتەرلىك، مەخپىيلەشتۈرۈش ۋە SBOM ئىسپاتى

`python3 tests/security/security_and_sbom_audit.py --sbom-out tests/sbom-v2.0.0.json` ئىجراسىدا بايقالغان ئەمەلىي نەتىجىلەر:

- **ئارقا سۇپا تور چاقىرىقى:** `0` — ئەپ قوزغالغاندا ياكى «قارلۇق ھەققىدە» / «ئەپنى يېڭىلاش» بېتى ئېچىلغاندا ئاپتوماتىك تورغا چىقمايدۇ؛ پەقەت ئىشلەتكۈچى ئۆزى باسقاندىلا يېڭىلاش تەكشۈرىدۇ.
- **يەرلىك مەخپىيلەشتۈرۈش (Encryption at Rest):** `KarlukCryptoVault` (AES-256-GCM + Android Keystore + بۇزۇلۇشتىن ساقلاش دەلىللىشى + 0-بىت يېپىپ پاكىز ئۆچۈرۈش).
- **سانلىق مەلۇمات ئىگىلىك ھوقۇقى (Data Sovereignty):** JSON، Markdown ۋە WAL-بىرلەشتۈرۈلگەن SQLite فورماتلىرىدا ئوچۇق زاپاسلاش/ئەسلىگە كەلتۈرۈش (ھۆججەت چوڭلۇقى ۋە SQLite بېشى قاتتىق تەكشۈرۈلىدۇ).
- **خىتاي API / مودېل / CDN / SDK ۋە ئېلان/تېلېمېترىيە:** `0` — بارلىق كۆرسەتكۈچلەر بويىچە 0 دانە قائىدىگە خىلاپلىق بايقالدى.
- **ئاساسلىق ھۆججەت ۋە Debug APK SHA-256 ئىمزالىرى:**
  - `app/build/outputs/apk/debug/app-debug.apk`: `2b9355ab8e1d51038ab48b45cb4941b147fb296f825a3a0688e6cb269b1f9e85`
  - `app/build.gradle.kts`: `303e9dbcc347ca24012e599b420b3a8784f796412936d26feeda40fec6f06f49`
  - `app/src/main/AndroidManifest.xml`: `517d7b34b9543db809e8ebf7fd1f65ff99644c1448500f7e95967b55ea0aa97c`
  - `app/src/main/java/com/example/core/security/KarlukCryptoVault.kt`: `1d68bd3bdbe0b8ae8279dd8a31f6433761236358d26c20d4fbb9372b60b1f146`
  - `app/src/main/java/com/example/data/backup/DataSovereigntyManager.kt`: `96615d2fde79773f5cbaa315a8f1f10f07fb544c0930d9afd629d83a1450da6c`
  - `app/src/main/java/com/example/data/media/AudioContentFilter.kt`: `5ab39895ea23af14288ccb468c1b53393e4013d1743d57a7fce61f6537034657`
  - `app/src/main/java/com/example/ui/MainViewModel.kt`: `f31631204d1b9926b98bd165f2383c3ca175fee2b450dd0eba403a3af9ce5707`

---

## 4. ئۈنۈمدارلىق كۆرسەتكۈچلىرى (Performance Metrics)

| ئۆلچەم | ئەمەلىي نەتىجە | چەك |
|---|---|---|
| `MainViewModel` + `QutadghuBilikRepository` سۈزۈش ۋاقتى | **82 ms (`0.082 s`)** | `< 1500 ms` |
| `KarlukCryptoVault` AES-256-GCM مەخپىيلەشتۈرۈش ۋە پاكىز ئۆچۈرۈش | **1.378 s** | مۇقىم |
| `DataSovereigntyManager` JSON/Markdown/SQLite زاپاسلاش-ئەسلىگە كەلتۈرۈش | **0.367 s** | مۇقىم |
| تولۇق E2E سەپەر (`Splash -> Home -> Id Kah -> Settings -> App Update -> Data Sovereignty -> Clean Wipe`) | **8.472 s** | مۇقىم |
| JVM Memory Heap Delta (سۈزۈش ۋە ViewModel قۇرۇلۇشى) | **< 64 MB** | `< 64 MB` |

---

## 5. تېست جەريانىدا بايقالغان ۋە ھەل قىلىنغان ئەمەلىي نۇقتىلار

1. **`HalalAudioFilterAgent` تىل تۈرلىنىش ئېنىقلىقى:** ئىجراچىسى «قارىم» بولغان ساپ ئاۋازلىق نەشىد («گۈزەل ئۇيغۇرچە نەشىد - مۇزىكىسىز») ئۈچۈن ماۋزۇدىكى «نەشىد» بەلگىسىنىڭ ئالدىنقى ئورۇنغا قويۇلۇشى تەڭشىلىپ، `ALLOWED_NASHEED` سۈپىتىدە توغرا تۈرلەندى.
2. **يېڭىلانغان `AppUpdateScreen` ۋە `DataSovereigntyScreen` سىيرىلىش تېستى:** تىك سىيرىلىدىغان بەتلەردىكى تۆۋەنكى كۇنۇپكىلار (`app_update_download_btn`، `data_clean_uninstall_btn`) `performScrollTo()` بىلەن ئېكرانغا چىقىرىلىپ، بارلىق E2E كۆرۈنۈشلىرى %100 ئۆتتى.
3. **سىياسىي ۋە دۆلەتچىلىك بۆلۈملىرى ۋە ئاتالغۇ پاكىزلىقى:** بارلىق 3 كىتاب ۋە 4 تىل ھۆججىتىدە «پەلسەپەۋى» ئاتالغۇسىنىڭ نۆل بولۇشى، «ئۇيغۇرلارنىڭ داستانى» ئىشلىتىلىشى ۋە `POLITICS_STATECRAFT` بۆلۈملىرىنىڭ تولۇق قاپلىنىشى ئاپتوماتىك تېست بىلەن ئىسپاتلاندى.
