# Changelog

All notable Vayu Android releases are documented here.

## v03.02.48-32
- Added **Transfer Speed Boost** (`Off`, `Fast 4 Connections`, `Extreme 8 Connections`) with automatic rate-limit backoff.
- Added **Delete All My Messages** for groups and forum topics with live progress and cancel support.
- Added **Custom Video Message Shapes** (`Circle`, `Squircle`, `Rounded Square`, `Hexagon`, `Octagon`, `Diamond`) across chats, floating PiP, and recording preview.
- Added **Quick Photo & Sticker Shortcuts** (`Copy Photo`, `Quick Save`, `Save Sticker as PNG`, and quick composer access).
- Added **Quote / Copy Transcriptions** with an optional Android 13+ on-device transcription fallback.
- Added **Hide Greeting Stickers** and cached custom **Timestamp Format** controls (seconds, 12/24-hour, date on bubbles).
- Added **Wider Channel Posts** toggle for broadcast channels.
- Added **Drag to Select Multiple Chats** support with edge auto-scroll.
- Added shareable **`tg://vayu_settings`** deep links with long-press copy and highlight pulse.
- Added **Background Update Checks** (`12h` periodic checks with one-time release notifications).

## v03.02.48-30
- Fixed high-priority WebPush-to-FCM relay cold-start registration overwrites, async wake-lock handling, and error reporting.
- Added aggregate relay health counters on the private admin dashboard.

## v03.02.48-29
- Initial high-priority WebPush-to-FCM relay integration and explicit Firebase initialization.
- Added consent-gated crash reporting and anonymous feature usage stats toggle.
- Locked theme persistence across restarts, cache clears, and app updates with Pure Black default seed.
- Fixed Decoy profile stability and filtered Decoy chat view to text and stickers only.
- Shipped 3-mode floating bottom pill navigation bar, compact progressive header blur, and monochrome UI polish.
