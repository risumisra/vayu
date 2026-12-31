<p align="center">
  <img src="assets/vayu-logo.svg" width="96" alt="Vayu">
</p>

<h1 align="center">Vayu</h1>

<p align="center">
  A minimalist, privacy-first Android Telegram client by Barbarik.
</p>

<p align="center">
  <a href="https://vayu.barbarik.dev"><img src="https://img.shields.io/badge/Website-vayu.barbarik.dev-111114.svg" alt="Website"></a>
  <a href="https://github.com/risumisra/vayu/releases/latest"><img src="https://img.shields.io/badge/Release-arm64--v8a-24242A.svg" alt="Latest Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-52525B.svg" alt="License"></a>
</p>

## Highlights

- **Pure Black Monochrome AMOLED:** `#000000` canvas, symmetrical `16dp` obsidian `#0D0D10` cards with subtle `#19191D` borders, progressive GPU header blur, monochrome read ticks, and customizable floating bottom pill navigation bar.
- **Single-Chat Lock & Realistic Decoy:** Native biometrics with `Use PIN` fallback, Unified or Per-Chat PINs, bidirectional Real/Decoy collision guard, immediate auto-relock on back/background/screen-off, `FLAG_SECURE` Recents protection, stealth hide from search, and decoy `ProfileActivity` media isolation.
- **Local SQLite Anti-Delete (`vayu_history.db`):** Keeps deleted messages, deleted chats, and edit history strictly on device with retention controls.
- **Quiet View-Once & TTL Media Saving:** One-tap corner download button on blurred previews and long-press `Save Quietly` saves to `Pictures/Vayu` or `Movies/Vayu` without opening the viewer or starting the timer.
- **Privacy Controls:** Stay Offline mode, Pulse Online scheduler, 3-Mode Read Receipts (`Normal`, `Read on Reply`, `Ghost Reply`), Hide Typing & Recording, Hide Story Views, Wrong-Chat Guard across all send paths, Snooze Chats, and Panic Mode.
- **Power Features:** Restricted Content (`noforwards`) bypass, Plain Fonts & Name Cleanup, Rich Formatting without Premium, Offline Chat Analytics, Local-Only Python `.plugin` support (`full` flavor, Python 3.11), and SHA-256 verified in-app updates.

## Build Requirements

- JDK 17
- Python 3.11 (`full` flavor)
- Android Gradle Plugin 9.1
- Android SDK 36 and NDK 29.0.14206865
- Target ABI: `arm64-v8a` (`:TMessagesProj:assembleFullArm64Release`)

## License

Licensed under GNU GPL v3.0 or later. See [LICENSE](LICENSE) and [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md).
