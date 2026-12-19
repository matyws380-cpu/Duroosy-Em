# Duroosy — GitHub Automated Release, Update Center & Community Setup Guide

## 1. GitHub Repository Coordinates (Configured)
Update Center is configured in `app/src/main/java/com/example/update/UpdateModels.kt`:
```kotlin
object UpdateConfig {
  const val GITHUB_OWNER: String = "matyws380-cpu"
  const val GITHUB_REPO: String = "Duroosy-Em"
  const val LATEST_JSON_BRANCH: String = "main"
}
```
Repository URL: `https://github.com/matyws380-cpu/Duroosy-Em.git`

> `UpdateRepository.parseLatestJson` supports both canonical keys (`changelogAr`, `minSupportedVersionCode`, `releaseDate`) and alias keys (`releaseNotesAr`, `minimumSupportedVersion`, `publishedAt`).

## 2. Add Repository Signing Secrets
Never commit `.jks`, `.keystore`, `keystore.properties`, or `debug.keystore.base64` to Git. Add these three secrets under **GitHub Repository → Settings → Settings → Secrets and variables → Actions**:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Single-line Base64 encoding of your release keystore (`base64 -w 0 release-upload.jks`) |
| `KEYSTORE_PASSWORD` | Store password for your release keystore |
| `KEY_PASSWORD` | Key password for the signing alias |

> **Important**: Always sign releases with the **same original release keystore**. The Update Center rejects any downloaded APK whose signing certificate SHA-256 does not match the currently installed app.

The workflow `.github/workflows/duroosy-release.yml`:
1. Runs `./gradlew :app:testDebugUnitTest --no-daemon`.
2. Decodes `KEYSTORE_BASE64` into `$RUNNER_TEMP/release-upload.jks`.
3. Builds a signed Release APK via `./gradlew :app:assembleRelease --no-daemon`.
4. Computes the APK `sha256` and `sizeBytes`, generates `latest.json`, and publishes both files to the GitHub Release.
5. Deletes `$RUNNER_TEMP/release-upload.jks` unconditionally in `if: always()`.

## 3. Firebase Community & Admin Setup
- **Project ID**: `gen-lang-client-0447035244`
- **Firestore Database ID**: `ai-studio-android-84acb4e7-975f-4f17-94f4-2c673dc60f38`
- **Admin Access**:
  - `matyws380@gmail.com` (with `email_verified == true`) is already enabled as bootstrap admin in `firestore.rules`.
  - To grant additional moderators access, create a document in Firestore Console at `/admins/<USER_UID>` with `{ "label": "Moderator", "createdAt": <Timestamp> }`.
- **Release Signing SHA-1 / SHA-256**: For Google Sign-In (`CredentialManager`) to work on Release APKs, add your **Release keystore SHA-1 and SHA-256** inside Firebase Console → Project Settings → Android app.
- **Optional Screenshot Uploads**: Bug reports currently store an optional local Photo Picker note (`attachmentNote`) without uploading images. To enable cloud screenshot uploads, enable **Firebase Storage** manually in Firebase Console.

## 4. Testing Rules Locally
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## 5. Publishing a New Version
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Commit and push to `main`.
3. Tag and push the release:
   ```bash
   git tag v5.1
   git push origin v5.1
   ```
   (Or trigger **Duroosy Automatic Release** manually via **Actions → Run workflow**.)

## 6. Building in Termux / Low-RAM Environments
```bash
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2
```
