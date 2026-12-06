# Permission request guide

## Rules
1. Explain the feature before showing a system permission prompt.
2. Ask only when the user activates that feature, not all at first launch.
3. Never describe a permission as permanent. Android and the user can revoke access.
4. Provide a settings shortcut and a clear feature-off state when access is missing.
5. Never upload private content until the user explicitly selects it and confirms sharing.
6. Do not attempt to bypass Android permission dialogs or special-access settings.

## Current implementation scope
- Internet: declared in the manifest; no runtime dialog.
- Notifications posted by MANW: request `POST_NOTIFICATIONS` at the point the user enables them on Android 13+.
- Photos/videos: use the Android system Photo Picker. The user chooses the individual items.
- Notification mirroring: not implemented yet. If added later, explain exactly what can be read and require the owner to enable Notification Listener access manually in Settings.

## Revoking access
Users can revoke runtime permissions from Android Settings > Apps > MANW SHADOW CONTROL > Permissions. Special access, if ever added, must have its own visible instructions and an in-app disable/unlink control.
