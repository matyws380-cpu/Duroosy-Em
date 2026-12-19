# Duroosy — Technical Audit (مراجعة المشروع التقنية)

## 1. Identity & Baseline Preserved
- **App Name**: دروسي / Duroosy (`versionName = "5.0"`, `versionCode = 5`)
- **Application ID**: `com.aistudio.duroosy.kqmtxr` (unchanged)
- **Namespace**: `com.example` (unchanged)
- **SDK Levels**: `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`
- **Core Stack**: Kotlin, Jetpack Compose, Material 3, Room (`version = 7`), DataStore Preferences, WorkManager (`2.10.0`), Firebase AI Logic (`Firebase.ai`) + App Check, Firebase Firestore & Auth (Google Sign-In via `CredentialManager`), Cairo & Tajawal local TTF fonts.
- **Firebase Project**: `gen-lang-client-0447035244` with named Firestore database `ai-studio-android-84acb4e7-975f-4f17-94f4-2c673dc60f38` (never `(default)`).
- **Signing**: Existing `signingConfigs` in `app/build.gradle.kts` preserved untouched; GitHub Actions reads signing values from repository Secrets.

## 2. Issues Identified & Resolved
1. **Royal Blue Redesign & Mascot Unification**: Updated Light/Dark themes (`Color.kt`, `Theme.kt`, `themes.xml`, `ProAnimations.kt`, `CosmicUiComponents.kt`, `HomeScreen.kt`) to the official Royal Blue palette (`#1247A8`, `#071B3A`, `#EAF3FF`, `#FFFFFF`, `#F5F7FB`, `#E5B64B`), and refreshed both `img_dorry_mascot.jpg` (33 KB) and Canvas `DorryMascot.kt`. Total `app/src/main/res/drawable/` is **311 KB**.
2. **WorkManager Smart Update Center**: Added background periodic checking (`UpdateCheckWorker`), resumable HTTP `Range` downloads (`UpdateDownloadWorker`, `Wi-Fi only` default, `StatFs` free-space check, skip re-download of valid APK, progress notification), strict pre-install verification (**SHA-256 + valid archive + matching `packageName` + strictly newer `versionCode` + matching signing certificate against installed app + HTTPS-only GitHub URL**), install-cancel APK retention with next-launch snackbar reminder, and non-locking `forceUpdate` backup export.
3. **Community System & Zero-Trust Firestore Rules**: Added **«مجتمع دروسي — رأيك يطوّرنا»** gated by Google Sign-In (`GetSignInWithGoogleOption`, zero anonymous or email/password auth), covering ratings, opinions with likes/comments/reports (no PII/email exposed), suggestions with anti-duplicate voting & vote-preserving admin merge, private bug reports (`DR-XXXXXX`), status notifications, pagination, client rate limiting, and server-verified admin moderation (`/admins/{uid}` + verified bootstrap email `matyws380@gmail.com`).
4. **Defensive Firestore Rules Check**: Added `'email' in request.auth.token` and `.get('email_verified', false)` guards inside `isAdmin()` in `firestore.rules` to eliminate undefined-property evaluation warnings during unauthenticated/no-email writes.
5. **Test Runner Fix for JSON Parsing**: Converted `firestore.test.js` to CommonJS (`@firebase/rules-unit-testing` + `node:test`) targeting `demo-no-project` and the named database ID, and annotated `DuroosyUpdateAndCommunityTest` with Robolectric so `org.json.JSONObject` tests execute cleanly.
6. **Preserved 5.0 Foundations**: Room v7 (`MIGRATION_6_7`), Backup v4 ZIP w/ SHA-256 & PDFs, `TIME_SET`/`TIMEZONE_CHANGED` reminder resilience, Dorry AI multi-turn context + 8 styles + Voice/TTS + Markdown, and `.github/workflows/duroosy-release.yml`.

## 3. Remaining External / Non-Code Actions
- Set real `GITHUB_OWNER` and `GITHUB_REPO` in `app/src/main/java/com/example/update/UpdateModels.kt` before enabling live in-app update checks.
- Add signing Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`) in GitHub repository settings before running the release workflow.
- Optional: Add extra admin UIDs as documents under `/admins/{uid}` in Firestore Console (`matyws380@gmail.com` with verified Google email is already bootstrapped in `firestore.rules`).
- Optional: Bug report screenshots currently use the zero-permission Android Photo Picker (`PickVisualMedia`) and store a local note (`attachmentNote`) without uploading images to cloud storage; enabling cloud screenshot uploads requires provisioning **Firebase Storage** in Firebase Console.

## 4. Security Baseline Summary
- Zero hardcoded API keys, passwords, or keystore files inside the repository; `grep` confirms **0 matches** in `app/src/main/` for `signInAnonymously`, `signInWithEmailAndPassword`, or hardcoded `.apps.googleusercontent.com` client IDs.
- Firestore rules enforce zero-trust default deny, strict `hasAll`/`hasOnly` schemas, `<= request.time` timestamp validation, immutable `createdAt`, `+/-1` counter integrity, private `bug_reports`, and verified admin access.
- Auto-updater enforces HTTPS GitHub domains, SHA-256 match, package identity, version monotonicity, and signing certificate match before opening the Android Package Installer.
