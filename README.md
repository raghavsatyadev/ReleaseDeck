<div align="center">

<img src="docs/icon.png" width="112" alt="ReleaseDeck icon">

# ReleaseDeck

**Updates the apps you installed from GitHub Releases, on Android and Windows, from one list.**

[![Release](https://img.shields.io/github/v/release/raghavsatyadev/ReleaseDeck?style=flat-square&color=1b6b46)](../../releases)
[![Platforms](https://img.shields.io/badge/Platforms-Android%2010%2B%20%7C%20Windows-3b4cca?style=flat-square)](#install)
[![License](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases) · [What it does](#what-it-does) · [Permissions](#privacy-and-permissions)

</div>

<p align="center">
  <img src="docs/screenshots/home-dark.png" width="31%" alt="List of followed apps with update marks, dark theme">
  <img src="docs/screenshots/detail-light.png" width="31%" alt="One app with its new version and release notes, light theme">
  <img src="docs/screenshots/setup-dark.png" width="31%" alt="Linking an app to its GitHub repository and choosing a file">
</p>

<p align="center">
  <img src="docs/screenshots/desktop-dark.png" width="92%" alt="ReleaseDeck on Windows">
</p>

## Install

**Android 10 or newer:** download the `arm64-v8a` `.apk` from [Releases](../../releases) (right for almost every phone) and open it.

**Windows 10 or 11:** download the `.msi` from [Releases](../../releases) and run it. The files are not signed with a paid certificate, so Windows SmartScreen may show a warning the first time.

## What it does

- **Finds your apps (Android):** reads the installed apps on the phone and matches the ones it knows to their GitHub repository. Any other app can be linked by pasting its repository or searching GitHub.
- **Follows any program (Windows):** pick an installed program or a portable one, name its repository, and choose which `.msi`, `.exe` or `.zip` to use.
- **Checks once a day:** when you open the app and 24 hours have passed, it asks GitHub for new releases. You can turn this off and use **Check updates** instead. Both share the same daily check.
- **Marks what is new:** each app with a newer version gets a mark and its release notes. Update one app, or all of them in a row.
- **Checks files before installing:** compares the download with GitHub's SHA-256 checksum when GitHub lists one. On Android it also compares the package name and the signing key with the installed app.

Good to know:

- It never downloads or installs anything by itself.
- The daily check runs only while the app is open, unless you turn on the background check. The setup asks for this once, and Settings has the switch.
  - **Android:** the check runs while the app is closed and shows a notification when there is a new version.
  - **Windows:** the switch is called **Start with Windows**. The app starts in the tray and stays there when you close its window.
- GitHub allows 60 requests an hour without an account. With a long list, add a GitHub token in Settings to raise that to 5,000.
- **Developer checks** in Settings lifts the daily limit on the button. GitHub's own limit still applies.
- An app that came from another store often has a different signing key. Android cannot update it with the file from GitHub, and ReleaseDeck tells you so before installing.

## Privacy and permissions

ReleaseDeck talks only to GitHub. It has no account, ads or tracking. Your list and the optional token are stored encrypted on the device.

- **See installed apps:** finds the apps on the phone and their versions. The full list stays on the phone. The name of one app is sent to GitHub only when you tap Search GitHub for it.
- **Install unknown apps:** lets ReleaseDeck install the updates you choose.
- **Internet:** reads releases and downloads files from GitHub.
- **Notifications:** asked for only when you turn on the background check.

<details>
<summary>Build from source</summary>

Needs JDK 21 and the Android SDK (platform 37.2).

```bash
git clone https://github.com/raghavsatyadev/ReleaseDeck.git
cd ReleaseDeck
./gradlew :androidApp:assembleDevDebug
./gradlew :desktopApp:run
```

`shared` holds the update logic and all screens, `androidApp` and `desktopApp` start them. Shared parts come from [AppKit](https://github.com/raghavsatyadev/AppKit).

</details>

## License

[MIT](LICENSE)
