# Orvi Player Pro

[![GitHub release (latest SemVer)](https://img.shields.io/github/v/release/guru-mandal/Orvi-Player-Pro.svg?logo=github&label=Release&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)
[![GitHub all releases](https://img.shields.io/github/downloads/guru-mandal/Orvi-Player-Pro/total?logo=github&label=Downloads&cacheSeconds=3600)](https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest)

**Orvi Player Pro is a modern Android media player built on `libmpv`, designed to combine powerful playback capabilities with a clean, easy-to-use Material 3 interface.**

- Simpler and easier-to-use UI
- Material 3 Expressive design
- Advanced configuration and scripting support
- Enhanced playback features (frame navigation, speed presets, sleep timer)
- Picture-in-Picture (PiP) and background playback
- Hardware and software decoding with high-quality rendering
- Network streaming (HTTP, HLS, DASH, RTSP)
- SMB, FTP, and WebDAV support
- Media picker with tree and folder view modes
- External subtitle and audio track support
- Zoom gestures and customizable touch controls
- Search functionality and custom playlist management
- Free, open source, and ad-free

Please report any bugs or issues in the [Issues](https://github.com/guru-mandal/Orvi-Player-Pro/issues) section.

---

## Installation

Download APKs from the [Orvi Player Pro releases page](https://github.com/guru-mandal/Orvi-Player-Pro/releases).

---

## Showcase

<div class="image-row" align="center">
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/player.png" width="98%" />
</div>

<div class="image-row" align="center" justify-content="space-between">
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/folderscreen.png" width="23.5%"/>
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/videoscreen.png" width="23.5%"/>
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/about.png" width="23.5%"/>
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/pip.png" width="23.5%"/>
</div>

<div class="image-row" align="center">
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/framenavigation.png" width="48.5%" />
  <img src="/fastlane/metadata/android/en-US/images/phoneScreenshots/chapters.png" width="48.5%" />
</div>

---

## Building

### Prerequisites

- JDK 17
- Android SDK (API 36, build tools 34.0.0+)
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
| `SIGNING_KEYSTORE` | Base64-encoded keystore file (`.jks` or `.keystore`) |
| `SIGNING_KEY_ALIAS` | Alias name used when creating the keystore |
| `SIGNING_STORE_PASSWORD` | Password for the keystore file |
| `KEY_PASSWORD` | Password for the key |

### Creating a Release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`
2. Commit the changes
3. Create and push a tag:
   ```bash
   git tag -a v1.0.0 -m "Release version 1.0.0"
   git push origin v1.0.0
   ```
4. GitHub Actions will build, sign, and publish the release APKs.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [LICENSE-ORVI.md](LICENSE-ORVI.md) for license terms and attribution notices.
