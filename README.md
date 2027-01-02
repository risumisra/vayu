<div align="center">
  <img src="assets/vayu-banner.jpg" width="100%" alt="Vayu for Android, a fast and private Telegram client">
  <br><br>
  <p>
    <a href="https://github.com/risumisra/vayu/releases/latest"><img src="https://img.shields.io/github/v/release/risumisra/vayu?label=release&color=18181B&labelColor=09090B" alt="Latest release"></a>
    <a href="https://github.com/risumisra/vayu/releases"><img src="https://img.shields.io/github/downloads/risumisra/vayu/total?color=18181B&labelColor=09090B" alt="Downloads"></a>
    <a href="https://github.com/risumisra/vayu/stargazers"><img src="https://img.shields.io/github/stars/risumisra/vayu?style=flat&color=18181B&labelColor=09090B" alt="Stars"></a>
    <a href="https://github.com/risumisra/vayu/actions/workflows/build-apk.yml"><img src="https://img.shields.io/github/actions/workflow/status/risumisra/vayu/build-apk.yml?branch=main&label=build&color=18181B&labelColor=09090B" alt="Build status"></a>
    <br>
    <img src="https://img.shields.io/badge/Android-7.0%2B-18181B?labelColor=09090B&logo=android&logoColor=white" alt="Android 7.0 or newer">
    <a href="https://vayu.barbarik.dev"><img src="https://img.shields.io/badge/Website-vayu.barbarik.dev-18181B?labelColor=09090B" alt="Website"></a>
    <a href="https://t.me/vayugramofficial"><img src="https://img.shields.io/badge/Channel-%40vayugramofficial-18181B?labelColor=09090B&logo=telegram&logoColor=white" alt="Official Channel"></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-18181B?labelColor=09090B" alt="License: GPLv3"></a>
  </p>
  <p>
    <a href="#download">Download</a> &middot;
    <a href="#vayu-vs-official-telegram">Compare</a> &middot;
    <a href="#features">Features</a> &middot;
    <a href="#privacy-and-security">Privacy</a> &middot;
    <a href="#build-from-source">Build</a> &middot;
    <a href="#license-and-credits">Credits</a>
  </p>
</div>

Vayu is a fast, open-source Telegram client for Android built for privacy, speed, and everyday calm. It uses your normal Telegram account and Telegram's servers, installs safely alongside the official app, and adds true black styling, single-chat locking with a realistic decoy, stealth read controls, local message history, and instant low-battery notifications.

<details>
<summary><b>Table of contents</b></summary>

- [Download](#download)
- [Vayu vs. Official Telegram](#vayu-vs-official-telegram)
- [Features](#features)
- [Privacy and security](#privacy-and-security)
- [Build from source](#build-from-source)
- [Project files](#project-files)
- [Questions](#questions)
- [Disclaimer](#disclaimer)
- [License and credits](#license-and-credits)

</details>

## Download

**[Download the latest release](https://github.com/risumisra/vayu/releases/latest)**

1. Download the `arm64-v8a` `.apk` file from the latest release.
2. Verify the SHA-256 digest against the attached `.sha256` file if you like.
3. Open the APK, allow installs from your browser when asked, and sign in with your Telegram account.

| | |
| --- | --- |
| Package ID | `com.barbarik.vayu` |
| Android | 7.0 or newer |
| Architecture | 64-bit ARM (`arm64-v8a`) |
| Side-by-side install | Yes, installs alongside official Telegram |
| Updates | In-app checks plus silent background update alerts |
| Official channel | [@vayugramofficial](https://t.me/vayugramofficial) |

## Vayu vs. Official Telegram

| Feature | Telegram | Vayu |
| --- | :---: | :---: |
| Chats, groups, channels, bots, folders, and stickers | Yes | Yes |
| Voice, video, and group calls | Yes | Yes |
| Secret chats | Yes | Yes |
| Single-chat lock with biometrics, PIN, and Decoy mode | No | Yes |
| Stealth hide chats from inbox and search | No | Yes |
| Read on Reply & Ghost Reply read receipts | No | Yes |
| Stay Offline mode & Pulse Online scheduler | No | Yes |
| Keep deleted messages & edited history locally | No | Yes |
| Custom emojis, reactions, bio & status without Premium | No | Yes |
| Quote & copy transcriptions + Android 13+ local fallback | No | Yes |
| Wrong-Chat Guard, Panic Mode, Shadow Notes & Snooze | No | Yes |
| Delete all your messages in a group or topic | No | Yes |
| 6 custom video message shapes & wider channel posts | No | Yes |
| 3-mode floating pill navigation bar | No | Yes |
| Transfer Speed Boost (up to 8 connections) | No | Yes |
| Background update alerts with checksum check | No | Yes |

## Features

### Privacy & Ghost Mode
- **Read Receipt Mode:** Choose `Normal`, `Read on Reply`, or `Ghost Reply` globally or per chat, with a one-tap `Send Read Receipt Now` action.
- **Stay Offline:** Stay offline while browsing and automatically go offline right after sending.
- **Pulse Online Scheduler:** Update presence only during a custom window you choose.
- **Hide Typing & Recording:** Suppress typing, uploading, and voice-recording indicators.
- **Hide Story Views:** View stories without sending read receipts back.
- **Keep Deleted & Edited History:** Preserve original text of deleted or edited messages privately on your device inside Saved History.
- **Restricted Content Controls:** Optional toggles for copy, save, clean-copy forward, and screenshots in restricted or secret chats.

### Lock & Security
- **Single-Chat Lock:** Lock individual conversations with automatic biometrics and Unified or Per-Chat PIN fallback. Automatically relocks on background, screen off, or exit with screenshot protection enabled.
- **Realistic Decoy Chat Mode:** A separate Decoy PIN opens a harmless text-and-sticker-only view with empty shared media tabs and optional decoy-sent history.
- **Stealth Hide Chat:** Remove private chats from both your main list and search results; open them only via the Real-PIN-gated Hidden Chats menu.
- **Wrong-Chat Guard:** Shows a quick confirmation step before sending messages into marked sensitive chats.
- **Panic Mode:** Blur, lock, or exit immediately with a triple-tap on the top bar avatar, double-tap on the action bar, or shaking your device.

### Display & Design
- **Pure Black AMOLED & Theme Lock:** True black canvas with obsidian cards that stays locked across restarts, cache clears, and updates, plus custom accent presets.
- **3-Mode Floating Bottom Pill Bar:** Switch live between `Icons & Text`, `Icons Only`, and `Text Only`, and toggle the optional Contacts tab without restarting.
- **Compact Progressive Header Blur:** Smooth header blur across Light, Dark, and Pure Black themes.
- **Custom Video Message Shapes:** Choose `Circle`, `Squircle`, `Rounded Square`, `Hexagon`, `Octagon`, or `Diamond` across chat playback, floating PiP, and recording preview.
- **Wider Channel Posts:** Expand broadcast channel posts comfortably without overlapping side actions.
- **Custom Message Timestamps:** Show seconds, force 12-hour or 24-hour time, or include the date right on chat bubbles.
- **Plain Fonts & Lookalike Filter:** Clean decorative Unicode fonts, extra symbols, and padding in names and messages while keeping raw usernames intact.
- **Hide Greeting Stickers & Custom Icons:** Suppress empty-chat greeting cards, toggle send animations, and pick monochrome launcher icons.

### Emojis, Productivity & Tools
- **Custom Emojis & Reactions Without Premium:** Send animated custom emojis inline, in bios, as local emoji status, and as reactions with other Vayu users.
- **Quote Transcriptions + On-Device Fallback:** Quote or copy voice and video transcriptions (full or selected words). On Android 13+, Vayu falls back to on-device speech recognition when built-in transcription is unavailable.
- **Delete All My Messages:** Cleanly delete your own sent messages in a group or forum topic in paced batches with live progress and cancel support.
- **Quick Photo & Sticker Shortcuts:** One-tap `Copy Photo`, `Quick Save`, sticker favorites, and `Save Sticker as PNG`.
- **Drag to Select Multiple Chats:** Long-press and drag across chat rows to select or deselect multiple conversations in one gesture.
- **Shadow Notes & Snooze Chats:** Keep private per-chat notes and temporarily tuck noisy chats away with automatic restore alerts.
- **Offline Chat Analytics:** Inspect local message counts and activity stats on your device.
- **Shareable Settings Links:** Long-press any setting row or heading in Vayu Preferences to copy a `tg://vayu_settings?...` link that scrolls directly to and highlights that control.
- **Regex Message Filters & Local Plugins:** Filter clutter locally and import your own local plugin files with no third-party catalogs.

### Speed, Notifications & Updates
- **Instant High-Priority Notifications:** Encrypted blind push relay wakes idle devices within seconds under normal battery settings without requiring unlimited battery.
- **Transfer Speed Boost:** Optional `Off` (default), `Fast (4 Connections)`, or `Extreme (8 Connections)` mode with automatic rate-limit backoff.
- **Idle Chat Memory Eviction:** Frees cached memory from idle conversations to keep scrolling smooth.
- **In-App & Background Updates:** Silent 12-hour background release checks with one-time notifications and checksum verification before installation.

## Privacy and security

Read the full details in [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

- Your chats, contacts, phone number, and messages stay strictly between your device and Telegram's servers.
- The high-priority push relay never reads, decrypts, or logs message contents, Telegram user IDs, or phone numbers.
- **Anonymous Usage Stats** (version and coarse feature counts only, toggleable in `Vayu Preferences -> Advanced`) and **Crash Reports** (asks before sending technical stack traces) are transparent and user-controlled.
- Every release APK is signed in GitHub Actions with checksum verification published alongside the file.

## Build from source

Requirements:
- JDK 17
- Python 3.11 (`full` flavor)
- Android SDK 36 and NDK 29.0.14206865

```bash
./gradlew :TMessagesProj:assembleFullArm64Release
```

Pass `APP_ID`, `APP_HASH`, and signing properties via `local.properties` or CI secrets. See `.github/workflows/build-apk.yml` for the exact release build configuration.

## Project files

- [CHANGELOG.md](CHANGELOG.md) &middot; release highlights and changes
- [PRIVACY.md](PRIVACY.md) &middot; what data stays local and what is sent
- [SECURITY.md](SECURITY.md) &middot; reporting issues and verifying APK checksums
- [LICENSE](LICENSE) &middot; GNU General Public License v3.0 or later
- [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md) &middot; upstream attribution terms

## Questions

**Does Vayu replace official Telegram?**
No. It uses package ID `com.barbarik.vayu` and installs cleanly alongside official Telegram.

**Are instant notifications reliable without unlimited battery?**
Yes. Vayu registers an end-to-end encrypted push relay that forwards wake signals at high priority under standard battery settings.

**How do I report a bug or request a feature?**
Open an issue on [GitHub](https://github.com/risumisra/vayu/issues) or join [@vayugramofficial](https://t.me/vayugramofficial).

## Disclaimer

Vayu is an independent open-source Telegram client. It is not affiliated with, endorsed by, or sponsored by Telegram FZ-LLC or the exteraGram team.

## License and credits

Vayu is free software licensed under the **GNU General Public License v3.0 or later** ([LICENSE](LICENSE)).

Vayu is based on [exteraGram](https://github.com/exteraSquad/exteraGram) (see [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md)) and [Telegram for Android](https://github.com/DrKLO/Telegram). All upstream copyright notices and license headers are preserved in their respective source files.
