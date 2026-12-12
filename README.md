# NothingStore

**All my Android apps in one place, each with its own download button.** NothingStore reads the latest
GitHub release of every app, picks the right APK and hands it to the Android installer.

[![Android CI](https://github.com/Real3rr0r303YT/NothingStore/actions/workflows/android.yml/badge.svg)](https://github.com/Real3rr0r303YT/NothingStore/actions/workflows/android.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

## Apps in the store

NothingCall · NothingNotes · NothingPacker · NothingClock · Calculator · NothingCalendar · NothingBattery ·
NothingCamera · NothingIsland · NothingStore · Jarvis-Android · EmojiFontCustomizer · OpenShorts · RomBooter · core-breach

## How it works

1. On start it asks the GitHub API for each app's latest release.
2. It picks the signed release APK, falls back to a debug APK and skips unsigned builds.
3. **Download** saves the APK with Android's download manager and opens the system installer.
   If a release has no APK, the button opens the release page instead.

The first install asks you to allow NothingStore as an install source. That's Android's own prompt.

## Install

Download `NothingStore-vX.Y.Z.apk` from [Releases](https://github.com/Real3rr0r303YT/NothingStore/releases/latest). Android 8.0+.

## Privacy

- No account, no analytics, no trackers, no Google libraries.
- The only network traffic goes to `api.github.com` and GitHub's release downloads.
- Permissions: `INTERNET` (GitHub) and `REQUEST_INSTALL_PACKAGES` (installer). No storage permission: APKs go to the app's own folder.

## Build

```powershell
./gradlew testDebugUnitTest assembleDebug
```

Add an app by adding one line to `CATALOG` in `Catalog.kt`. Push a tag like `v1.0.0` to publish a release.

## Notes

- GitHub allows 60 unauthenticated API calls per hour per IP. One refresh uses 15.

## Support

☕ [Buy me a coffee](https://buymeacoffee.com/3rr0r303yt) · Website: [NothingFanPage](https://github.com/Real3rr0r303YT/NothingFanPage)

**Made by 3rr0r303YT on TikTok** · [GPL-3.0](LICENSE)
