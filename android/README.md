# MANW SHADOW CONTROL — Android

## Build
- JDK 17
- Android SDK Platform 35
- Gradle 8.9
- Android Gradle Plugin 8.7.3

From the repository root:
```bash
cd android
gradle assembleDebug
``
APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Features in 0.1.x
- Arabic RTL black/red starter UI.
- Pairing form for HTTPS API URL, device name and six-digit code.
- Calls `POST /v1/pair` and `POST /v1/device/heartbeat`.
- Device token encrypted at rest using Android Keystore AES-GCM.
- Notification permission requested only after the user taps its option (Android 13+).
- System document picker allows the user to select images/videos; selections remain local and are not uploaded.

## Pairing
1. Start the API and Telegram bot using `server/README.md` and `bot/README.md`.
2. Send `/pair` to the allowlisted Telegram bot.
3. Enter the API HTTPS URL, device name and one-time code in the app.
4. Tap "ربط هذا الهاتف", then "اختبار الاتصال بالخادم".

## Not implemented
- Media upload or remote browsing.
- Notification forwarding.
- Remote camera/microphone access.
- Remote deletion or factory reset.
- Dashboard live connection.

Permissions are requested only when the related feature is used. Android permissions can be revoked by the user or system.
