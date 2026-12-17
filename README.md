# NothingStore

**Every Nothing app in one place, with install, update and automatic update checks.** NothingStore reads the latest
GitHub release of every app, compares it with what you have installed and hands the right APK to the Android installer.

[![Android CI](https://github.com/Real3rr0r303YT/NothingStore/actions/workflows/android.yml/badge.svg)](https://github.com/Real3rr0r303YT/NothingStore/actions/workflows/android.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

## Apps in the store

NothingCall · NothingNotes · NothingPacker · NothingClock · Calculator · NothingCalendar · NothingBattery ·
NothingCamera · NothingIsland · NothingStore

## How it works

- Each app shows **INSTALL**, **UPDATE TO vX.Y.Z** or **OPEN**, based on the version installed on your phone.
- **What's new**: tapping **UPDATE** first shows the release notes from GitHub, so you see what changed before installing.
- **UPDATE ALL** downloads every pending update at once.
- **Automatic update check**: twice a day in the background. When something is new you get one notification;
  tap it and press UPDATE ALL. Turn it off with the switch at the top.
- It prefers the signed release APK, falls back to a debug APK and skips unsigned builds.
  If a release has no APK, the button opens the release page.

Android always asks before installing, and the first time it asks you to allow NothingStore as an install source.
Silent installs are only possible for system apps.

## Install

Download `NothingStore-vX.Y.Z.apk` from [Releases](https://github.com/Real3rr0r303YT/NothingStore/releases/latest). Android 8.0+.

## Privacy

- No account, no analytics, no trackers, no Google libraries.
- The only network traffic goes to `api.github.com` and GitHub's release downloads.
- Permissions: `INTERNET` (GitHub), `REQUEST_INSTALL_PACKAGES` (installer), `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (update check). No storage permission: APKs go to the app's own folder.

## Build

```powershell
./gradlew testDebugUnitTest assembleDebug
```

Add an app with one line in `CATALOG` (`Catalog.kt`) and its package in the `<queries>` list of `AndroidManifest.xml`. Push a tag like `v1.0.0` to publish a release.

## Notes

- GitHub allows 60 unauthenticated API calls per hour per IP. One refresh uses 10; results are reused for 10 minutes.
- From v1.1.0 releases are signed with a fixed release key, so NothingStore can update itself. Coming from v1.0.0, uninstall once.

## Support

☕ [Buy me a coffee](https://buymeacoffee.com/3rr0r303yt) · Website: [NothingFanPage](https://github.com/Real3rr0r303YT/NothingFanPage)

**Made by 3rr0r303YT on TikTok** · [GPL-3.0](LICENSE)

## License

Copyright (C) 2026 Real3rr0r303YT

Licensed under the GNU General Public License v3.0 (GPLv3). See [LICENSE](LICENSE).
