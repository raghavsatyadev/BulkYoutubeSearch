<div align="center">

# BYS: Bulk YouTube Search

**Paste or import a list of song names, find the matching YouTube videos in the background, and play or review them on Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-1b6b46?style=flat-square)](#how-to-use)
[![Stack](https://img.shields.io/badge/Jetpack-Compose-3b4cca?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases)

</div>

<p align="center">
  <img src="docs/screenshots/dashboard.png" width="23%" alt="Home screen with two songs ready to search" />
  <img src="docs/screenshots/found-songs.png" width="23%" alt="Found songs with release dates" />
  <img src="docs/screenshots/search-songs.png" width="23%" alt="Import a JSON list, search and share results" />
  <img src="docs/screenshots/home-light.png" width="23%" alt="Home screen in the light theme" />
</p>

<p align="center">
  <img src="docs/screenshots/player-fullscreen.png" width="65%" alt="Full-screen landscape player" />
</p>

## In action

<p align="center">
  <img src="docs/media/demo.gif" width="260" alt="Bulk YouTube Search demo" />
</p>

---

## What It Does

- **Paste and search:** Paste song names or topics on the home screen, split them by line or comma, edit them as chips, and search them all at once.
- **Background bulk search:** Pick a JSON list of song names (or a previously exported links file) and let WorkManager look up every video on YouTube automatically, including daily resume runs when quota resets.
- **Automatic API key rotation:** Store multiple YouTube Data API keys in the app. When one key reaches its daily quota, BYS switches to the next available key automatically.
- **First-run setup:** Explains how lists are split (new lines, commas, semicolons, and bullet marks) with a live example, lets you set your default separator, and lets you save a YouTube Data API v3 key.
- **Search, filter, and sort:** Filter your library by one or more artists, search by song or channel name, and sort by title, artist, or YouTube release date.
- **Built-in playback and side-by-side review:** Watch videos in the app (or switch the tap action in the settings menu to open YouTube or side-by-side review), use picture-in-picture or full-screen landscape mode, and compare YouTube matches side by side with a local videos folder. Mark each one Match, Not match, or Rejected; reviews can be exported and backed up.
- **Light or dark:** The sun/moon button on the home screen changes the theme with a circular reveal, and dashboard cards and review rows grow into the screens they open.

---

## How to Use

1. Install the APK from **[Releases](../../releases)**.
2. Open **API keys** on the home screen and add at least one YouTube Data API v3 key.
3. Paste song names on the home screen and tap **Search**, or open **Queue** to pick a JSON array of song titles.
4. Browse results in the found songs list, or export the matched links as JSON to share or back up.

The latest release can be older than `master`, so it may not yet include everything described here.

---

## Privacy and Permissions

- The app shows Google AdMob banner ads. Where the law requires it, you are asked for consent first; the privacy policy and ad choices are in the menu on the home screen. See the [privacy policy](https://raghavsatyadev.github.io/projects/bys/privacy/).
- **Internet:** YouTube searches, playback, and ads.
- **Install and delete apps (GitHub APK only):** lets the app update itself from GitHub Releases.
- Your API keys and found songs are stored on the device. The found songs database is encrypted. Crash logs are optional and stay on the device.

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

- `keys.json` (YouTube API keys) and your signing keystore are gitignored and stay local. Only Dev builds bundle `keys.json`; Prod release builds never do, so users add their own keys in the app.
- Every setting (including API keys) lives in one JSON file that an automated script or AI agent can read or push over `adb`. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

</details>

---

## Support

My apps and tools are free and open source. If one saves you time, you can support the work:

| India (UPI) | International (GitHub Sponsors) |
| :---: | :---: |
| <a href="https://raghavsatyadev.github.io/donate/"><img src="https://raghavsatyadev.github.io/donate/upi-qr.png" width="136" alt="UPI QR code for satyadev@goaxb" /></a><br />`satyadev@goaxb` · [Open donate page](https://raghavsatyadev.github.io/donate/) | [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on_GitHub-raghavsatyadev-1b6b46?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)<br />One-time or monthly via GitHub Sponsors |

## License

Licensed under the [MIT License](LICENSE).
