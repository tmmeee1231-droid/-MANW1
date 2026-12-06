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
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Implemented in 0.1.0
- Native Android Java application with Arabic RTL black/red starter UI.
- Notification permission is requested only after tapping the notification option (Android 13+).
- System document picker lets the user choose multiple images/videos.
- Selected media remains local; this version does not upload or remotely expose files.
- GitHub Actions workflow builds a debug APK and stores it as an artifact.

## Not connected yet
- Device pairing and authenticated backend.
- Telegram bot.
- Remote status synchronization.

## Permission policy
Permissions are requested only when the related feature is used. Android permissions can be revoked by the user or system; the app never promises permanent access.

See `permissions/permissions-list.md` and `permissions/permissions-guide.md` for the reviewed permission inventory and user-facing rules. The manifest is at `app/src/main/AndroidManifest.xml`.
