# Orvi Player Pro

[![GitHub release (latest SemVer)](https://img.shields.io/github/v/release/guru-mandal/Orvi-Player-Pro.svg?logo=github&label=Release&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)
[![GitHub all releases](https://img.shields.io/github/downloads/guru-mandal/Orvi-Player-Pro/total?logo=github&label=Downloads&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)

**Orvi Player Pro is a modern Android video & music player built on `libmpv`, combining powerful playback with a clean, ad-free Material 3 interface.**

## Features

### Video Player
- **4K HDR / Dolby Vision / 120 FPS** playback via `libmpv`, FFmpeg & `libplacebo` (`HW+`, `HW`, `Auto`, `SW`)
- **Continue Watching Hero Card** on Home with thumbnail, progress bar & instant resume
- **Seekbar Thumbnail Preview** while scrubbing local videos
- **Scene Bookmarks** — save, rename, delete, and jump to favorite timestamps
- **Subtitle Touch Gestures** — pinch to resize and drag vertically to reposition subtitles live
- **Subtitle Character Encoding** (`Auto`, `UTF-8`, `Win-1252`, `Win-1256`, `Win-1251`, `ISO-8859-1`, `GB18030`, `Shift_JIS`) with instant reload
- **Night Mode (Loudness Normalization)** quick toggle right inside the Audio Track sheet
- **Quick Tools**: **Jump to Time** (`HH:MM:SS`), **Deinterlace** (`Off` / `Auto` / `On`), and **Play as Audio** (background playback)
- **Live Debanding** (`Off` / `CPU` / `GPU`) and **Per-Folder Intro / Outro Skip** (with optional auto-skip)
- **Dual Subtitles**, custom fonts, live delay adjustment, and styling
- **Live Clock & Battery HUD**, **Quick Skip Intro**, and **Smart Up Next Countdown**
- **A–B Loop**, **Frame Navigation**, **Frame Snapshot**, **Mirror/Flip**, and **Anime4K Shaders**
- **Video Color Controls & Presets** (brightness, contrast, saturation, gamma, hue, sharpness)
- **Picture-in-Picture (PiP)** and background playback

### Music & Audio Player
- **Dedicated Music Library Tab** with Search, Sort (`Recent` / `Name` / `Duration`), Play All & Shuffle
- **Fullscreen Now Playing UI** with full-bleed album art, smooth skip animation & Favorites
- **Read-only Auto-Cycling Badge** — alternates every 5s between audio quality (`OPUS • 151 kbps • 48 kHz • Stereo`) and connected output device name (Bluetooth / USB / HDMI)
- **10-Band Custom Audio Equalizer + Preamp** and 6 presets (`Flat`, `Bass Boost`, `Vocal Boost`, `Cinema`, `Music`, `Treble Boost`)
- **Slowed + Reverb** (`Off`, `Slowed`, `Nightcore`, live Speed/Reverb/Bass sliders & pitch lock)
- **Sleep Timer** with quick presets, **smooth volume fade-out**, and **End of video/track** auto-pause
- **Synced Lyrics (`.lrc`)** with auto-scroll & tap-to-seek, plus **Playing Queue** sheet

### Library, Privacy & Design
- **Tablet Adaptive Layout** — left `NavigationRail` and 2-column Music grid on wide screens
- **Smart Library Filters** (`In Progress`, `Recently Added`, `Duplicates` finder)
- **Home Screen Mini Widget**, **App Shortcuts** (`Music`, `Recents`, `Streams`), and **Quick Settings Tile**
- **Private Vault (PIN + Fingerprint Lock)** to protect hidden folders with salted SHA-256 verification and native biometric unlock
- **Full Backup & Restore** (settings, bookmarks, network shares, playlists & watch history via XML)
- **Instant Library Sync** so newly downloaded media appears without restarting the app
- **Network Streaming** (HTTP, HLS, DASH, RTSP) with **Stream URL History**, plus **SMB, FTP, and WebDAV**
- **Free, open source, and ad-free**

Please report any bugs or issues in the [Issues](https://github.com/guru-mandal/Orvi-Player-Pro/issues) section.

---

## Installation

Download signed APKs from the [Orvi Player Pro releases page](https://github.com/guru-mandal/Orvi-Player-Pro/releases) or visit the [Orvi Player Pro Pages site](https://guru-mandal.github.io/Orvi-Player-Pro/).

---

## Showcase

<div align="center">
  <img src="docs/screenshots/video-player.webp" width="98%" alt="Orvi Player Pro Landscape Video Player" />
</div>

<div align="center">
  <img src="docs/screenshots/home.webp" width="31%" alt="Orvi Player Pro Home" />
  <img src="docs/screenshots/music-player.webp" width="31%" alt="Orvi Player Pro Fullscreen Music Player" />
  <img src="docs/screenshots/about.webp" width="31%" alt="Orvi Player Pro About" />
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
   git tag -a v2.9.0 -m "Release version 2.9.0"
   git push origin v2.9.0
   ```
4. GitHub Actions will build, sign, verify, and publish the release APKs.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [LICENSE-ORVI.md](LICENSE-ORVI.md) for license terms and attribution notices.
