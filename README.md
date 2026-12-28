<div align="center">

<img src="docs/icon.png" width="112" alt="ReleaseDeck icon">

# ReleaseDeck

**Updates the apps you installed from GitHub Releases, on Android and Windows, from one list.**

[![Release](https://img.shields.io/github/v/release/raghavsatyadev/ReleaseDeck?style=flat-square&color=1b6b46)](../../releases)
[![Platforms](https://img.shields.io/badge/Platforms-Android%2010%2B%20%7C%20Windows-3b4cca?style=flat-square)](#install)
[![License](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases) · [Install](#install) · [What it does](#what-it-does) · [Permissions](#privacy-and-permissions)

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/home-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/home-light.png">
    <img src="docs/screenshots/home-dark.png" width="31%" alt="List of followed apps with update status and Update all button">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/detail-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/detail-light.png">
    <img src="docs/screenshots/detail-light.png" width="31%" alt="App detail screen showing version change, checksum check and release notes">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/setup-dark.png">
    <source media="(prefers-color-scheme: light)" srcset="docs/screenshots/setup-light.png">
    <img src="docs/screenshots/setup-dark.png" width="31%" alt="Editing an app repository, picking an APK asset and toggling pre-releases">
  </picture>
</p>

<p align="center">
  <img src="docs/screenshots/desktop-dark.png" width="92%" alt="ReleaseDeck two-pane window on Windows">
</p>

## Install

1. **Android 10 or newer:** open [Releases](../../releases) and download `ReleaseDeck-1.0.1-arm64-v8a.apk` (`arm64-v8a` fits almost every modern phone). Also published: `armeabi-v7a`, `x86` and `x86_64` APKs, plus `SHA256SUMS.txt` to verify downloads.
2. **Windows 10 or 11:** open [Releases](../../releases) and download `ReleaseDeck-1.0.1.msi` (or `ReleaseDeck-1.0.1.exe`). Verify with `SHA256SUMS.txt` if you like. Files are not signed with a paid certificate, so Windows SmartScreen may show a warning the first time.
3. Follow the short setup guide on first launch, then tap **Add apps** to follow your installed GitHub Releases apps.

## What it does

- **Finds your apps (Android):** reads installed apps, matches known repositories, and suggests `owner/repo` guesses for `io.github.*` and `com.github.*` packages for your confirmation. Add matched apps in one tap with **Add N**, or link any other app by pasting a URL or searching GitHub.
- **Follows installed and portable programs (Windows):** reads the Windows Registry uninstall hives (skipping system components and browser web apps), honors GitHub URL hints, and lets you pick which `.msi`, `.exe` or `.zip` asset to follow.
- **Starter catalog:** **More apps by Raghav** on the add screen lists more of the author's apps for Android or Windows. Tap one to open it with the repository filled in, follow it, then install it from its page.
- **Three Windows install modes:** run `.msi` (`/passive /norestart`) or `.exe` installers with optional custom silent arguments (such as `/S` or `/quiet`), unpack `.zip` archives into a folder with backup, rollback and zip-slip protection, or copy a portable `.exe` while keeping the previous filename.
- **Checks once a day:** checks GitHub once every 24 hours (polled every 5 minutes while the app is started) and skips if every app was already checked within 24 hours. Manual **Check updates** and the open-app check share the same 24-hour gate. Retrying failed apps and checking a newly added app do not spend the daily check.
- **Per-app controls:** update one app or all of them in a sequential queue, skip a version, mark unclear versions as installed, include pre-releases per app, or stop following without uninstalling. Release notes show a clean Markdown subset (headings, bullets, bold, code blocks and clickable links, capped at 80 lines).
- **Verifies downloads before installing:** checks GitHub's SHA-256 digest when provided. On Android it also checks the package name and `minSdk` before opening a `PackageInstaller` session, and for an app that is already installed, the signing certificate (including rotated signing history) and version code.

Good to know:

- ReleaseDeck never downloads or installs an update by itself.
- The daily check runs only while the app is open, unless you turn on background checks during setup or in Settings:
  - **Android:** runs via WorkManager (connected network, 6-hour schedule) and posts a notification when a new version is found.
  - **Windows:** the switch is called **Start with Windows**. The app starts in the tray (`--tray`), stays there when you close the window, and polls every 5 minutes.
- GitHub allows 60 requests an hour without a token. Add a read-only personal access token in Settings to raise that to 5,000 an hour. The token is sent only to `api.github.com` and dropped on redirects.
- **Developer checks** in Settings lifts the 24-hour cap on the manual button. GitHub's own hourly limit still applies.
- On Android, the GitHub release build (`GitRelease`) can update ReleaseDeck itself from Settings (updated last when queued). On Windows, ReleaseDeck does not self-update yet; follow it manually or download the next release from GitHub.
- An app installed from another store often uses a different signing key. Android cannot replace it with a GitHub APK, and ReleaseDeck warns you before installing.

## Privacy and permissions

ReleaseDeck has no account, ads or analytics. Your tracked app list and optional GitHub token are stored in a Room 3 database encrypted at rest (Android Keystore or Windows DPAPI) and excluded from Android cloud backup. Optional crash diagnostics (`DiagnosticsManager`) can prompt once on first run and send redacted reports only to GitHub if you choose to file one.

- **See installed apps (`QUERY_ALL_PACKAGES`):** finds installed apps and their versions. The full list stays on the device; one app's name is sent to GitHub only when you tap Search GitHub for it.
- **Install unknown apps (`REQUEST_INSTALL_PACKAGES` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION`):** lets ReleaseDeck hand the updates you approve to the system installer.
- **Internet:** reads GitHub Releases and downloads files you choose.
- **Notifications (`POST_NOTIFICATIONS`):** requested only when you turn on background checks.

<details>
<summary>Build from source &amp; developer notes</summary>

Needs JDK 21, the Android SDK (`platform 37.2` and `build-tools;37.0.0`), and access to AppKit catalog `0.2.34` on JitPack (or `mavenLocal`).

```bash
git clone https://github.com/raghavsatyadev/ReleaseDeck.git
cd ReleaseDeck
./gradlew :androidApp:assembleDevDebug
./gradlew :desktopApp:run
```

`shared` holds the update engine, Room database and Compose Multiplatform screens. `androidApp` and `desktopApp` provide platform startup and installers. Shared modules come from [AppKit](https://github.com/raghavsatyadev/AppKit).

</details>

## Related Projects

ReleaseDeck recognizes these apps when they are installed and offers them in its starter catalog for Android or Windows (DashLink has no Windows download yet): [OpenPlayer](https://github.com/raghavsatyadev/OpenPlayer), [OpenEQ](https://github.com/raghavsatyadev/OpenEQ), [PhoneBackup](https://github.com/raghavsatyadev/PhoneBackup), [JobFinder](https://github.com/raghavsatyadev/JobFinder), [DashLink](https://github.com/raghavsatyadev/DashLink), [DeskDeck](https://github.com/raghavsatyadev/DeskDeck), [AndroidWorld](https://github.com/raghavsatyadev/AndroidWorld), [TVFreedom](https://github.com/raghavsatyadev/TVFreedom), [WardenPlus](https://github.com/raghavsatyadev/WardenPlus), [GrammarFix](https://github.com/raghavsatyadev/GrammarFix), [CashbackPicker](https://github.com/raghavsatyadev/CashbackPicker), [BulkYoutubeSearch](https://github.com/raghavsatyadev/BulkYoutubeSearch), [SCUS](https://github.com/raghavsatyadev/SimpleCricketUmpireScorer) and [CameraButton](https://github.com/raghavsatyadev/CameraButton). It is built with [AppKit](https://github.com/raghavsatyadev/AppKit).

## License

[MIT](LICENSE)
