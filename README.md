# Orvi Player Pro

[![GitHub release (latest SemVer)](https://img.shields.io/github/v/release/guru-mandal/Orvi-Player-Pro.svg?logo=github&label=Release&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)
[![GitHub all releases](https://img.shields.io/github/downloads/guru-mandal/Orvi-Player-Pro/total?logo=github&label=Downloads&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)

**Orvi Player Pro is a modern, ad-free Android video, music & IPTV player built on `libmpv`, combining powerful playback with a sleek Material 3 interface.**

## Features

### Video Player
- **4K HDR / Dolby Vision / 120 FPS** playback via `libmpv`, FFmpeg & `libplacebo` (`HW+`, `HW`, `Auto`, `SW`)
- **Continue Watching Hero Card** on Home with thumbnail, progress bar & instant resume
- **Seekbar Thumbnail Preview** while scrubbing local videos
- **Scene Bookmarks** — save, rename, delete, and jump to favorite timestamps
- **Subtitle Touch Gestures** — pinch to resize and drag vertically to reposition subtitles live
- **Subtitle Quick Sync & Online Search** — `-500ms` / `-100ms` / `Reset` / `+100ms` / `+500ms` chips plus pre-filled **OpenSubtitles** & **SubDL** lookup
- **Subtitle Character Encoding** (`Auto`, `UTF-8`, `Win-1252`, `Win-1256`, `Win-1251`, `ISO-8859-1`, `GB18030`, `Shift_JIS`) with instant reload
- **Extended Subtitle Auto-Load** (`.srt`, `.ass`, `.ssa`, `.vtt`, `.sub`, `.idx`, `.sup`, `.smi`, `.ttml`)
- **Night Mode (Loudness Normalization)** quick toggle right inside the Audio Track sheet
- **Quick Tools**: **Jump to Time** (`HH:MM:SS`), **Deinterlace** (`Off` / `Auto` / `On`), and **Play as Audio** (background playback)
- **Live Debanding** (`Off` / `CPU` / `GPU`) and **Per-Folder Intro / Outro Skip** (with optional auto-skip)
- **Dual Subtitles**, custom fonts (`.ttf`, `.otf`, `.ttc`, `.woff`, `.woff2`), live delay adjustment, and styling
- **Live Clock & Battery HUD**, **Quick Skip Intro**, and **Smart Up Next Countdown**
- **A–B Loop**, **Frame Navigation**, **Frame Snapshot**, **Mirror/Flip**, and **Anime4K Shaders**
- **Video Color Controls & Presets** (brightness, contrast, saturation, gamma, hue, sharpness)
- **Picture-in-Picture (PiP)** and background playback

### Music & Audio Player
- **Music Library Tabs (`Songs`, `Artists`, `Albums`, `Folders`, `Favorites`, `Recently played`, `Most played`)** with real **album cover thumbnails**, Search, Sort (`Recent` / `Name` / `Duration`), Play All, Shuffle, Share & **Add to Playlist**
- **Fullscreen Now Playing UI** with **seamless full-bleed album art** and **dynamic album-driven theme** that smoothly transitions colors with each track
- **Smooth Volume Fade-In** on Play, Next & Previous (1.4s ease-out ramp, toggleable in Audio Settings)
- **Gapless Audio Playback** (`Off` / `Auto (weak)` / `Always on`) via native MPV `gapless-audio`
- **Read-only Auto-Cycling Badge** — alternates every 5s between live audio quality (`OPUS • 151 kbps • 48 kHz • Stereo`) and connected output device name (Bluetooth / USB / HDMI)
- **Upgraded Playing Queue** — drag to reorder, remove items, clear upcoming, save as playlist, and restore the last full queue (no 200-track Binder limit)
- **In-app mini-player** with artwork, previous/play/pause/next, reopen and close; music continues while browsing
- **Device music only** — library and saved music queues use local audio files; network streaming remains in its separate Network tab.
- **10-Band Custom Audio Equalizer + Preamp** and 6 presets (`Flat`, `Bass Boost`, `Vocal Boost`, `Cinema`, `Music`, `Treble Boost`)
- **Slowed + Reverb** (`Off`, `Slowed`, `Nightcore`, live Speed/Reverb/Bass sliders & pitch lock)
- **Sleep Timer** with quick presets, **smooth volume fade-out**, and **End of video/track** auto-pause
- **Lyrics** — synced sidecar/imported LRC with auto-scroll & tap-to-seek, plus embedded text when exposed by MPV

### IPTV / Live TV & Network Streaming
- **🇮🇳 Live TV India** — built-in free IPTV preset using the user-provided public India M3U list; loads on first tap and can be refreshed. Individual channel availability varies.
- **IPTV / Live TV in Network Tab** — add **M3U / M3U8 URLs**, import local playlist files, or connect via **Xtream Codes login** (Server URL, username & password)
- **Channel Logos (`tvg-logo`)**, **Category Filter Chips (`group-title`)**, and **Favorite Channels** (`★ Favorites`)
- **Live Stream Resilience** — auto-reconnect (`reconnect=1`) plus custom **HTTP `User-Agent`** and **`Referer`** headers
- **XMLTV EPG** — import XML/XML.GZ file or XMLTV URL, search schedules, and see current programmes on channels with matching `tvg-id`
- **Extended Playlist Formats** — `.m3u`, `.m3u8`, `.pls`, `.xspf`, and `.cue`
- **Unified Network Browsers** — **SMB, FTP, and WebDAV** with full **24 video + 26 audio** format support
- **Stream URL Protocols** — `http`, `https`, `rtmp`, `rtmps`, `rtp`, `rtsp`, `mms`, `mmst`, `mmsh`, `tcp`, `udp`

### Library, Localization, Privacy & Testing
- **Hindi (`values-hi`) + English** localization with **106** translated Hindi strings
- **In-App What's New Dialog** on first launch after updating (also accessible in About)
- **Tablet Adaptive Layout** — left `NavigationRail` and 2-column Music grid on wide screens
- **Smart Library Filters** (`In Progress`, `Recently Added`, `Duplicates` finder)
- **Home Screen Mini Widget**, **App Shortcuts** (`Music`, `Recents`, `Streams`), and **Quick Settings Tile**
- **Private Vault (PIN + Fingerprint Lock)** to protect hidden folders with salted SHA-256 verification and native biometric unlock
- **Full Backup & Restore** (settings, bookmarks, network shares, playlists & watch history via XML)
- **Automated Unit Tests (`JUnit 4`)** run in CI on every PR and release (`LrcParser`, `M3UParser`, `ExtendedPlaylistParser`, `XmltvEpgParser`, `XtreamCodesHelper`, `SubtitleSearchHelper`, `FileTypeUtils`, `TrackFadeIn`, `AudioEnums`)
- **Free, open source, and ad-free**

---

## Supported Formats

- **Video (24):** `mp4`, `mkv`, `avi`, `mov`, `wmv`, `flv`, `webm`, `m4v`, `3gp`, `3g2`, `mpg`, `mpeg`, `m2v`, `ogv`, `ts`, `mts`, `m2ts`, `vob`, `divx`, `xvid`, `f4v`, `rm`, `rmvb`, `asf`
- **Audio (26):** `mp3`, `flac`, `m4a`, `aac`, `ogg`, `opus`, `wav`, `wma`, `alac`, `ape`, `dsf`, `dff`, `aiff`, `mka`, `aif`, `aifc`, `oga`, `m4b`, `amr`, `ac3`, `eac3`, `mp2`, `caf`, `au`, `mid`, `midi` (actual decoding depends on native build)
- **Subtitles (9):** `srt`, `ass`, `ssa`, `vtt`, `sub`, `idx`, `sup`, `smi`, `ttml`
- **Lyrics & Playlists:** `lrc`, `m3u`, `m3u8`, `pls`, `xspf`, `cue`
- **Fonts & Covers:** `ttf`, `otf`, `ttc`, `woff`, `woff2`, `jpg`, `jpeg`, `png`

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

Configure these repository secrets under **Settings** → **Secrets and variables** → **Actions**:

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
   git tag -a v3.1.0 -m "Orvi Player Pro v3.1.0"
   git push origin v3.1.0
   ```
4. GitHub Actions runs unit tests, builds, signs, verifies, and publishes the release APKs.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [LICENSE-ORVI.md](LICENSE-ORVI.md) for license terms and attribution notices.
