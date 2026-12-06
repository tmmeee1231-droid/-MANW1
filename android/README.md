# MANW SHADOW CONTROL — Android

## Build the starter app
- Open the `android/` folder in Android Studio.
- Use JDK 17 and Android SDK 35.
- Android Gradle Plugin: 8.7.3; Kotlin: 2.0.21.
- The app module is in `app/`.

If Gradle 8.9 is installed locally, run from this folder:
```bash
gradle assembleDebug
```
The debug APK is normally generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Included in version 0.1.0
- Arabic RTL black/red starter screen.
- Notification permission request when the user taps the notification option (Android 13+).
- Android system document picker for user-selected photos/videos.
- Selected media stays local; this starter version does not upload files.

## Not connected yet
- Device pairing and authenticated backend.
- Telegram bot.
- Remote status synchronization.

## Permission policy
Permissions are requested only when the related feature is used. Android permissions can be revoked by the user or system; the app never promises permanent access.

See `permissions/permissions-list.md` and `permissions/permissions-guide.md` for the reviewed permission inventory and user-facing rules. The manifest is at `app/src/main/AndroidManifest.xml`.
