# MANW Android permissions inventory

This file is the single review list for Android permissions. Keep it in sync with `app/src/main/AndroidManifest.xml`.

| Permission / access | Why it is needed | How it is granted |
|---|---|---|
| `INTERNET` | Connect securely to the MANW server | Normal install-time permission; no runtime prompt |
| `POST_NOTIFICATIONS` | Show notifications from MANW (Android 13+) | Runtime prompt, only when the user turns notifications on |
| Android Photo Picker | Let the user select photos/videos to share with their own account | System picker; no broad media-library permission required |
| Notification Listener access | Optional future feature for user-selected notification mirroring | Must be enabled manually by the device owner in Android Settings; do not enable or hide this step programmatically |

## Explicitly not requested

- No `READ_SMS`, contacts, call logs, microphone, camera, accessibility-service, device-admin, or broad all-files access.
- No broad `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` permission in the initial design; use Android Photo Picker for user-selected media.
- No permission to silently erase files, wipe the phone, or perform a factory reset.

Any new permission must be added here first with its purpose, user-facing explanation, Android version behavior, and revocation path, then reviewed before adding it to the manifest.
