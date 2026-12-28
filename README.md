<div align="center">

# BYS: Bulk YouTube Search

**Paste or import a list of song names, find the matching YouTube videos in the background, and play or review them on Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-1b6b46?style=flat-square)](#how-to-use)
[![Stack](https://img.shields.io/badge/Jetpack-Compose-3b4cca?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases) · [Portfolio page](https://raghavsatyadev.github.io/projects/bys/)

</div>

<p align="center">
  <img src="docs/screenshots/dashboard.png" width="23%" alt="Home screen in dark theme with two songs ready to search" />
  <img src="docs/screenshots/found-songs.png" width="23%" alt="Found songs library with video thumbnails, channels, and release dates" />
  <img src="docs/screenshots/search-songs.png" width="23%" alt="Queue screen to import a JSON list, search YouTube, and share results" />
  <img src="docs/screenshots/home-light.png" width="23%" alt="Home screen in light theme with two songs ready to search" />
</p>

<p align="center">
  <img src="docs/screenshots/player-fullscreen.png" width="65%" alt="Full-screen landscape player" />
</p>

## In action

<p align="center">
  <img src="docs/media/demo.gif" width="260" alt="Bulk YouTube Search demo showing Found Songs, artist filtering, and Manage API keys" />
</p>

---

## What It Does

- **Paste and search:** Paste song names or topics on the home screen. BYS splits them by new line, comma, semicolon, or leading bullet marker (`-`, `*`, `•`), lets you edit them as chips, and queues them all at once.
- **Background bulk search and retry limit:** Pick a JSON list of song names (or a previously exported links file) and let WorkManager look up every video on YouTube, with daily resume runs when quota resets. Songs that return empty 3 times stop auto-retrying and appear in a stopped-songs banner on Home and Queue with one-tap retry.
- **Automatic API key rotation:** Store multiple YouTube Data API v3 keys in the app. When one key reaches its daily quota, BYS switches to another ready key until Pacific midnight reset.
- **First-run setup:** Explains how lists are split (new lines, commas, semicolons, and bullet markers) with a live example, lets you choose a default separator, and lets you add a YouTube Data API v3 key.
- **Search, filter, and sort:** Filter your library by one or more artists, search by song or channel name, and sort by title, artist, or YouTube release date (filled in 50 videos per request).
- **Built-in playback and side-by-side review:** Watch videos in the app (or change the tap action in Settings to open YouTube or side-by-side review), use picture-in-picture or full-screen landscape mode, and compare YouTube matches against a local videos folder. Mark each one Match, Not match, or Rejected. Reviews export to JSON and back up daily to `bys_backup.json` in the picked videos folder (restored automatically when you re-pick the folder).
- **Light or dark:** The sun/moon button on the home screen switches the theme with a circular reveal, and dashboard cards and review rows grow into the screens they open.

---

## How to Use

1. Download the APK from **[Releases](../../releases)** and install it. Pick `arm64-v8a.apk` for almost all modern phones, or `armeabi-v7a.apk` for older 32-bit phones.
2. Open **API keys** on the home screen, tap **Add Key**, and add at least one YouTube Data API v3 key from Google Cloud Console.
3. Paste song names on the home screen and tap **Search**, or open **Queue** to pick a JSON array of song titles or an exported links file.
4. Browse results in **Found Songs**, review them against a local folder in **Review**, or export matched links as JSON from **Queue**.

GitHub Releases (`GitRelease`) match the features described here; `master` may occasionally contain newer internal updates such as baseline profiles. You can also keep BYS updated automatically alongside other GitHub-released apps with [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck).

---

## Privacy and Permissions

- The app shows Google AdMob banner ads and full-screen interstitial ads on some Queue actions (Select file, Search, Retry stopped, and Share result file). Where the law requires it, you are asked for consent first; the privacy policy and ad choices are in the menu on the home screen. Release builds also use Firebase Crashlytics, Firebase Analytics, and App Check / Play Integrity. See the [privacy policy](https://raghavsatyadev.github.io/projects/bys/privacy/).
- **Internet:** YouTube Data API searches, video playback, ads, and GitHub update checks (`GitRelease`).
- **Install and delete apps (GitHub APK only):** lets the app update itself from GitHub Releases.
- Your API keys, found songs, and reviews are stored on the device. Found songs and reviews live in an encrypted Room database (`bys_encrypted.db`). Optional diagnostic logs stay on the device unless you share them.
- For automated settings transfer over `adb`, `settings.current.json` is written only when `settings-export.request` is present and is deleted when leaving the screen.

---

## For Developers

<details>
<summary>Build from source &amp; developer notes</summary>

Build the debug APK:

```bash
git clone https://github.com/raghavsatyadev/BulkYoutubeSearch.git
cd BulkYoutubeSearch
./gradlew :app:assembleDevDebug
```

- `keys.json` (YouTube API keys) and your signing keystore are gitignored and stay local. Only Dev builds bundle `keys.json`; Prod and Git release builds never do, so users add their own keys in the app.
- Every setting (including API keys) lives in one JSON file that an automated script or AI agent can read or push over `adb`. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

</details>

---

## Related Projects

- [OpenPlayer](https://github.com/raghavsatyadev/OpenPlayer): Offline-first Android music player for local files and self-hosted libraries.
- [ReleaseDeck](https://github.com/raghavsatyadev/ReleaseDeck): Tracks and updates GitHub-released apps on Android and desktop.
- [AppKit](https://github.com/raghavsatyadev/AppKit): Shared Kotlin and Compose Multiplatform modules used by BYS.

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
