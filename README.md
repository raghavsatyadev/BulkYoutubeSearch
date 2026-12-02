<div align="center">

# 🎵 BYS — Bulk YouTube Search

**Give it a list of song names; it finds each one on YouTube in the background and builds a playable library on your phone.**

[![Platform](https://img.shields.io/badge/Platform-Android-0f766e?style=flat-square)](#for-developers)
[![UI](https://img.shields.io/badge/UI-Material%203%20Expressive-7c3aed?style=flat-square)](#what-it-does)
[![License: MIT](https://img.shields.io/badge/License-MIT-f59e0b?style=flat-square)](LICENSE)

</div>

| Found songs | Search, filter &amp; sort | Player |
| :---: | :---: | :---: |
| ![Found songs](docs/screenshots/found-songs.png) | ![Sort menu](docs/screenshots/sort-menu.png) | ![Player](docs/screenshots/player.png) |

| Artist filter | Home | Full screen |
| :---: | :---: | :---: |
| ![Artist filter](docs/screenshots/artist-filter.png) | ![Home](docs/screenshots/dashboard.png) | ![Full screen player](docs/screenshots/player-fullscreen.png) |

---

## What It Does

- **Hands-free bulk search:** Import a JSON list of song names (or an exported video links file) and let the app find every match on YouTube automatically in the background.
- **Smart API key rotation:** Add multiple YouTube Data API keys in the app; when one hits its daily quota, BYS switches to the next key automatically.
- **Fast search, filters &amp; sorting:** Search by song or artist, filter by one or more artists with chips, and sort by title, artist, or YouTube release date.
- **Built-in player:** Watch right inside the app, pop out to picture-in-picture while multitasking, or switch to full-screen landscape in one tap.
- **Set up by an AI agent:** every setting (API keys included) lives in one JSON file an agent can read or push over adb. See **[Settings for AI agents](docs/agent-settings.md)** and the [settings schema](docs/settings.schema.json).

---

## For Developers

<details>
<summary>Build commands &amp; local setup</summary>

```bash
./gradlew :app:assembleDevDebug       # debug APK
./gradlew :app:assembleProdRelease    # release APK (requires keystore & keys.json)
bash scripts/ci-local.sh              # ktfmt + compile check
```

- `keys.json` (YouTube API keys) and your signing keystore are gitignored and stay local.
- Coding agents start at [AGENTS.md](AGENTS.md).

</details>

---

## Support

<div align="center">

<a href="https://raghavsatyadev.github.io/donate/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raghavsatyadev.github.io/donate/card-dark.png">
    <img src="https://raghavsatyadev.github.io/donate/card-light.png" width="720" alt="Support my work: scan the QR or copy the UPI ID satyadev@goaxb">
  </picture>
</a>

</div>

```text
satyadev@goaxb
```

<div align="center">

Outside India:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor_on-GitHub-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/raghavsatyadev)

</div>

## License

Licensed under the [MIT License](LICENSE).
