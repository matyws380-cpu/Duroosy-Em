# Duroosy Release Readiness Report — v5.2.0 (versionCode 7)

**Date**: 2026-12-20
**App**: دُرُوسي | Duroosy
**Repository**: `https://github.com/matyws380-cpu/Duroosy-Em`
**Live Published Release (prior baseline)**: `v5.0.1` (`versionCode = 6`, `apkUrl` on GitHub Releases, `releaseDate = 2026-12-19`)
**Prepared Candidate**: `v5.2.0` (`versionCode = 7`)
**Overall Readiness Status**: **READY FOR CI RELEASE BUILD & DEVICE QA** (Not yet signed/published or tested on physical hardware)

---

## 1. Preserved Identity & Upgrade Compatibility

| Property | Value | Status |
|---|---|---|
| `applicationId` | `com.aistudio.duroosy.kqmtxr` | Preserved (unchanged) |
| `namespace` | `com.example` | Preserved (unchanged) |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `36` / `36.1` | Preserved (unchanged) |
| `signingConfigs` (`release` & `debugConfig`) | Environment-driven upload key (`upload`) & template `debug.keystore` | Preserved (untouched) |
| `buildTypes` (`release` minify/shrink, `debug`) | Unchanged | Preserved |
| `versionCode` | Upgraded `5` → **`7`** (strictly > live `v5.0.1` `versionCode = 6`) | Verified via unit test |
| `versionName` | Upgraded `"5.0"` → **`"5.2.0"`** | Verified |
| Admin email in `firestore.rules` | `matyws380@gmail.com` (`email_verified == true`) | Preserved (unchanged) |
| `metadata.json` capability | `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` | Preserved |
| Room Database | Schema v7 with 6 explicit migrations (`1→2`..`6→7`), NO destructive fallback | Verified |
| Secrets / Keystore Exposure | Zero hardcoded passwords, private keys, or keystore contents | Verified |

---

## 2. Changes Implemented & Verified in This Audit Pass

1. **Release Version & Workflow Safety**:
   - `app/build.gradle.kts`: Bumped `versionCode` from `5` to `7` and `versionName` from `"5.0"` to `"5.2.0"` so upgrades over live `v5.0.1` (`versionCode = 6`) succeed cleanly.
   - `.github/workflows/duroosy-release.yml`: Updated default `release_version` to `"5.2.0"`, updated release changelog notes, and added a best-effort `Sync latest.json to main branch` step (`continue-on-error: true`) so `raw.githubusercontent.com/matyws380-cpu/Duroosy-Em/main/latest.json` stays aligned with GitHub Release assets.
   - `latest.json`: Updated template metadata to `versionName: "5.2.0"`, `versionCode: 7`, `releaseDate: "2026-12-20"`, keeping `apkUrl: ""` and `sha256: ""` strictly empty (populated only by CI on real release build).
2. **Visual Brand Consistency**:
   - `app/src/main/java/com/example/ui/DuroosyNavDrawerAndBars.kt`: Replaced stray purple `Color(0xFF8B5CF6)` with theme `primary` (Royal Blue token).
3. **Accessibility Compliance (48.dp Touch Target)**:
   - `app/src/main/java/com/example/ui/screens/HomeScreen.kt`: Added `Modifier.minimumInteractiveComponentSize()` before `.size(38.dp).clickable` on `StudentAvatarBadge`.
4. **Dorry AI Teaching Modes Expansion**:
   - `app/src/main/java/com/example/ai/DorryAiContext.kt`: Added 3 dedicated modes (`ANSWER_EVAL`, `CONCEPT_COMPARISON`, `FROM_ZERO`), expanding total styles from 8 to **11** while preserving backward compatibility with persisted `AiTutorLevel`.
5. **Automated Guardrail Tests**:
   - `app/src/test/java/com/example/CurriculumSystemTest.kt`: Added `releaseIdentityAndVersionCodeExceedPublishedV501()` and `dorryExplanationStylesIncludeAllElevenModes()`.
6. **Audit & Source Documentation**:
   - `DUROOSY_FULL_AUDIT.md`
   - `CURRICULUM_SOURCE_REGISTER.md`
   - `CURRICULUM_COMPLETENESS_REPORT.md`
   - `DUROOSY_RELEASE_READINESS.md` (this file)

---

## 3. Executed Verification Results (Cloud Build Environment)

| Check | Command / Tool | Result | Exact Details |
|---|---|---|---|
| Full Android compilation | `compile_applet` | **PASSED** | Build succeeded with zero errors |
| Local JVM / Robolectric unit tests | `./gradlew :app:testDebugUnitTest --no-daemon` | **PASSED** (55s) | **45 / 45 tests passed**, 0 failed, 0 errors, 0 skipped across 7 suites |
| `CurriculumSystemTest` | Robolectric (SDK 36, `ar`) | **PASSED** | 13/13 passed (incl. catalog integrity, 164 videos, 747 questions, backup round-trip, `versionCode > 6`, 11 AI styles) |
| `DuroosyUpdateAndCommunityTest` | JUnit / Robolectric | **PASSED** | 9/9 passed |
| `DuroosyV4RegressionTest` | JUnit / Robolectric | **PASSED** | 8/8 passed |
| `DuroosyV5Test` | JUnit / Robolectric | **PASSED** | 7/7 passed |
| `Stage2FeaturesTest` | JUnit / Robolectric | **PASSED** | 6/6 passed |
| `ExampleRobolectricTest` & `ExampleUnitTest` | JUnit / Robolectric | **PASSED** | 2/2 passed |
| Live `main/latest.json` probe | HTTPS GET | **PASSED** | Returned `v5.0.1` / `versionCode = 6` (`200 OK`) |
| Google Drive links probe (18 URLs) | HTTPS probe | **17 / 18 OK, 1 BLOCKED** | Link `#18` (`1PcseGerzvj7B0IfMTrlcgagPH6P3emDL`) returned `HTTP 401 Unauthorized` |

---

## 4. NOT Executed in This Environment (Required Before Public Release)

The following checks **cannot** run in the cloud container and must be executed by CI / maintainer before announcing `v5.2.0` to students:

1. **Signed Release APK Build**: Needs GitHub Actions secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) to sign with the real upload key and verify `apksigner` certificate matches live `v5.0.1`.
2. **Real-Device Upgrade Test (`v5.0.1` → `v5.2.0`)**: Install signed `v5.2.0` directly over an installed `v5.0.1` device and verify Room DB migration, curriculum progress, bookmarks, notes, and offline PDFs are preserved without data loss.
3. **In-App Updater End-to-End Test**: Confirm a device running `v5.0.1` detects `v5.2.0` from `main/latest.json`, downloads the APK with resumable HTTP Range support, passes SHA-256 + PackageManager checks, and launches the installer.
4. **Tablet / Multi-Window Layout QA (e.g., Galaxy Tab A9+)**: Physically inspect Navigation Rail / bottom bar, PDF reader, YouTube WebView embed playback, and RTL Arabic typography across portrait/landscape.
5. **Live Firebase & Gemini AI End-to-End Test**: Verify Google Sign-In, Firestore rules reads/writes with verified user, and live `ANSWER_EVAL` / `CONCEPT_COMPARISON` / `FROM_ZERO` prompts in Dorry AI.
6. **Android Lint Full Run (`lint_applet`)**: Not run routinely during fast compile/test cycle; recommend running in CI before tagging `v5.2.0`.

---

## 5. Known Blockers & Honest Content Gaps (Post-Release Roadmap)

- **Google Drive Source `#18` (`1PcseGerzvj7B0IfMTrlcgagPH6P3emDL`)**: Returns **HTTP 401 Unauthorized** — maintainer must make the file public or supply an alternate link before indexing.
- **Large Virus-Scan-Gated PDFs on Google Drive**: 4 large commercial PDFs (`الوافي`, `المعاصر`, `الأضواء`) show Drive's scan-warning HTML on automated GETs and remain **reference-only** (not copied verbatim, respecting copyright).
- **Incomplete Page-Level Indexing**: 50/82 lessons have verified `page_start`/`page_end` (Arabic 31, Physics Term 1 7, History Term 2 12). Remaining 32 lessons (History Term 1, English 6 units, Physics Term 2 pending, and the 8 smaller subjects) still have `page_start = null` intentionally until verified directly from official MOE PDFs.
- **Room `exportSchema = false`**: Recommended to enable schema JSON export in a future release for automated migration testing.
- **User-added URLs in `StudyRepository.kt`**: Consider enforcing HTTPS-only for new external links while preserving existing student entries.

---

## 6. Recommended Tag & Release Sequence

1. Commit and push the verified changes to `main`.
2. Ensure GitHub Actions secret permissions allow `contents: write` for the `Sync latest.json to main branch` step (if branch protection blocks pushes, update `latest.json` via PR or disable branch push on that step — workflow uses `continue-on-error: true` so the release itself will still publish).
3. Trigger `.github/workflows/duroosy-release.yml` with tag `v5.2.0`.
4. Verify the published GitHub Release contains `duroosy-v5.2.0.apk`, `latest.json`, and matching SHA-256 checksum.
5. Perform the real-device upgrade test over `v5.0.1` before sharing the update with students.
