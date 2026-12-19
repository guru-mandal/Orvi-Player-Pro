# Orvi Player Pro

[![GitHub release (latest SemVer)](https://img.shields.io/github/v/release/guru-mandal/Orvi-Player-Pro.svg?logo=github&label=Release&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)
[![GitHub all releases](https://img.shields.io/github/downloads/guru-mandal/Orvi-Player-Pro/total?logo=github&label=Downloads&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)

**Orvi Player Pro is a modern Android media player built on `libmpv`, designed to combine powerful playback capabilities with a clean, easy-to-use Material 3 interface.**

## Features

- **Material 3 Expressive UI** with clean dark mode and floating bottom navigation
- **Audio Equalizer & Bass Boost Presets** (`Flat`, `Bass Boost`, `Vocal Boost`, `Cinema`, `Music`, `Treble Boost`) powered by `mpv` `lavfi` filters
- **Seekbar Thumbnail Preview** while scrubbing local videos
- **Quick Skip Intro** customizable skip chips (`-Xs`, `+30s`, `+60s`, `+Xs`)
- **Smart Up Next Countdown** overlay before the end of a video with **Play Now** / **Cancel**
- **Private Vault (PIN Lock)** to protect hidden folders with salted SHA-256 verification
- **Full Backup & Restore** (settings, network shares, playlists, and watch history via XML)
- **Instant Library Sync** so newly downloaded videos appear without restarting the app
- **Dual Subtitles** with live delay adjustment and styling options
- **A–B Loop**, **Frame Navigation**, **Frame Snapshot**, **Mirror/Flip**, and **Anime4K Shaders**
- **Picture-in-Picture (PiP)** and background playback
- **Network Streaming** (HTTP, HLS, DASH, RTSP) plus **SMB, FTP, and WebDAV**
- **Video Color Controls & Presets** (brightness, contrast, saturation, gamma, hue, sharpness)
- **Free, open source, and ad-free**

Please report any bugs or issues in the [Issues](https://github.com/guru-mandal/Orvi-Player-Pro/issues) section.

---

## Installation

Download signed APKs from the [Orvi Player Pro releases page](https://github.com/guru-mandal/Orvi-Player-Pro/releases).

---

## Showcase

<div class="image-row" align="center">
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/player.png" width="98%" alt="Orvi Player Pro Video Player" />
</div>

<div class="image-row" align="center">
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/folderscreen.png" width="31%" alt="Orvi Player Pro Folders" />
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/videoscreen.png" width="31%" alt="Orvi Player Pro Video List" />
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/about.png" width="31%" alt="Orvi Player Pro About" />
</div>

---

## Building

### Prerequisites

- JDK 17
- Android SDK (API 36.1, build tools 34.0.0+)
- Git (for version information in builds)

### APK Variants

- **universal**: Works on all devices (larger size)
- **arm64-v8a**: Modern 64-bit ARM devices (recommended for most users)
- **armeabi-v7a**: Older 32-bit ARM devices
- **x86**: Intel/AMD 32-bit devices
- **x86_64**: Intel/AMD 64-bit devices

---

## Releases

### Setting Up Release Signing

To enable automatic signing for release builds in GitHub Actions, configure these repository secrets under **Settings** → **Secrets and variables** → **Actions**:

| Secret Name | Description |
| --- | --- |
| `SIGNING_KEYSTORE` | Base64-encoded keystore file (`.jks` or `.p12`) |
| `SIGNING_KEY_ALIAS` | Alias name used when creating the keystore |
| `SIGNING_STORE_PASSWORD` | Password for the keystore file |
| `KEY_PASSWORD` | Password for the key |

### Creating a Release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`
2. Commit the changes
3. Create and push a tag:
   ```bash
   git tag -a v1.3.0 -m "Release version 1.3.0"
   git push origin v1.3.0
   ```
4. GitHub Actions will build, sign, verify, and publish the release APKs.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [LICENSE-ORVI.md](LICENSE-ORVI.md) for license terms and attribution notices.
