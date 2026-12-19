# Duroosy — Development Roadmap (خارطة الطريق)

## Completed in 5.0 + Update Center & Community Refresh
- [x] Official **Royal Blue** redesign across Light & Dark themes (`#1247A8`, `#071B3A`, `#EAF3FF`, `#FFFFFF`, `#F5F7FB`, `#E5B64B`) and updated **Dorry (`دُرّي`)** 3D & Compose Canvas mascot (all 10 expressions).
- [x] **WorkManager Smart Update Center** (`UpdateCenterScreen.kt`, `UpdateWorkers.kt`, `UpdateRepository.kt`): periodic checks, resumable HTTP `Range` downloads, `Wi-Fi only` default, `StatFs` free-space check, SHA-256 + signing certificate + package/version verification, install-cancel retention + next-launch snackbar reminder, and non-locking `forceUpdate` backup button.
- [x] **Community System («مجتمع دروسي — رأيك يطوّرنا»)** (`CommunityScreen.kt`, `CommunityAdminPanel.kt`, `CommunityRepository.kt`, `GoogleAuthHelper.kt`): Google Sign-In (`CredentialManager`), ratings, opinions (likes/comments/abuse reports, no PII), feature suggestions (anti-duplicate voting & admin merge preserving votes), private bug reports (`DR-XXXXXX`, Photo Picker local note, opt-in device info), status notifications, pagination, rate limiting, and server-verified Admin Panel.
- [x] **Hardened Firestore Rules (`firestore.rules`)**: tested 6/6 against single-DB emulator on port `8085` and deployed via `fax.DeployRules`.
- [x] **Dorry AI Tutor**: multi-turn memory windowing, 8 explanation styles, Markdown rendering, voice input (`ar-EG`), TTS playback with speed control, save-reply-as-note, and bounded retry.
- [x] Study tools backed by Room v7: **مساعد الحفظ**, **تدبر وفهم**, and **بنك الأسئلة** + Focus Timer 5-min break chip.
- [x] Backup v4 ZIP bundle with PDFs and SHA-256 integrity checks + legacy v1–v3 JSON restore compatibility.
- [x] GitHub Actions automated signed release workflow + drawable optimization (**311 KB**).

## Planned for 5.1 (Maintenance & Polish)
- [ ] Configure real `GITHUB_OWNER`/`GITHUB_REPO` in `UpdateConfig` and optionally point `latestJsonUrl` directly to GitHub Release asset (`releases/latest/download/latest.json`).
- [ ] Optional: Provision **Firebase Storage** if cloud upload of bug report screenshot images is desired beyond the local `attachmentNote`.
- [ ] Switch remaining deprecated Material icons to `Icons.AutoMirrored.*` variants.
- [ ] Add ongoing Focus Timer foreground notification actions (Pause / Resume / Complete).

## Planned for 5.2+ (Growth)
- [ ] Exportable study summary cards & weekly habit analytics charts.
- [ ] Expanded automated Compose UI navigation tests on Robolectric.
