# Privacy Policy

Vayu is an open-source Telegram client for Android. This page describes honestly what stays on your device and what minimal technical data optional features send.

## Telegram Account & Messages
- Vayu connects directly to Telegram's official servers using your Telegram account.
- Vayu does not collect, store, read, or transmit your phone number, Telegram user ID, contacts, chat IDs, chat names, or message contents to any Vayu server.
- Features like Single-Chat Lock, Decoy mode, Saved History, Shadow Notes, Offline Chat Analytics, and local transcriptions run and stay strictly on your device.

## Instant High-Priority Push Relay
- When **Instant High-Priority Push** is enabled (default ON), Vayu generates a random device UUID and an end-to-end encrypted WebPush keypair on your phone.
- Only the random UUID and Firebase Cloud Messaging token are stored so Telegram's encrypted push alerts can be forwarded to your device at high priority without requiring unrestricted battery settings.
- The relay never receives your encryption keys, never decrypts message content, and validates incoming requests against Telegram's published server IP ranges.
- Turning off **Instant High-Priority Push** in `Vayu Preferences -> Notifications` unregisters the device immediately.

## Anonymous Usage Stats (Toggleable)
- Enabled by default and toggleable anytime in `Vayu Preferences -> Advanced -> Anonymous Usage Stats`.
- Generates a random app-only install UUID (cleared when turned off).
- Sends coarse, non-personal counts only: app version, build number, Android API level, theme mode, bottom pill style, and boolean feature flags.
- Never sends Telegram accounts, phone numbers, contacts, chats, or message contents.

## Crash Reports (Consent-Gated)
- Toggleable in `Vayu Preferences -> Advanced -> Crash Reports`.
- When an unexpected crash occurs, Vayu asks for confirmation on the next launch before sending the technical stack trace, app version, Android API level, and device model.
- Reports are sent only when you approve them.

## Background Update Checks
- Checks `https://api.github.com/repos/risumisra/vayu/releases/latest` every 12 hours when enabled in `Vayu Preferences -> Updates`.
- No personal data or account identifiers are included in the request.

## Contact
Questions or privacy concerns can be raised via [GitHub Issues](https://github.com/risumisra/vayu/issues) or [@vayugramofficial](https://t.me/vayugramofficial).
