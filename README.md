<div align="center">

# BYS: Bulk YouTube Search

**Import a JSON list of song names, find every matching YouTube video in the background, and play or review them on Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-1b6b46?style=flat-square)](#how-to-use)
[![Stack](https://img.shields.io/badge/Jetpack-Compose-3b4cca?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-d97706?style=flat-square)](LICENSE)

[Download](../../releases)

</div>

<p align="center">
  <img src="docs/screenshots/dashboard.png" width="19%" alt="Home screen" />
  <img src="docs/screenshots/found-songs.png" width="19%" alt="Found songs" />
  <img src="docs/screenshots/sort-menu.png" width="19%" alt="Sort menu" />
  <img src="docs/screenshots/artist-filter.png" width="19%" alt="Artist filter" />
  <img src="docs/screenshots/player.png" width="19%" alt="In-app player" />
</p>

<p align="center">
  <img src="docs/screenshots/player-fullscreen.png" width="65%" alt="Full-screen landscape player" />
</p>

---

## What It Does

- **Background bulk search:** Pick a JSON list of song names (or a previously exported links file) and let WorkManager look up every video on YouTube automatically, including daily resume runs when quota resets.
- **Automatic API key rotation:** Store multiple YouTube Data API keys in the app. When one key reaches its daily quota, BYS switches to the next available key automatically.
- **Search, filter, and sort:** Filter your library by one or more artists, search by song or channel name, and sort by title, artist, or YouTube release date.
- **Built-in playback and side-by-side review:** Watch videos in the app, use picture-in-picture or full-screen landscape mode, and compare YouTube matches against a local videos folder.
- **Quick theme switch:** A sun/moon button in the top bar changes light or dark at once with a circular reveal, and dashboard cards and review rows grow into the screens they open.

---

## How to Use

1. Install the APK from **[Releases](../../releases)**.
2. Open **Manage API keys** and add at least one YouTube Data API v3 key.
3. Open **Search Songs**, pick a JSON array of song titles, and start the search.
4. Browse results in **Found Songs** or export the matched links as JSON to share or back up.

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
