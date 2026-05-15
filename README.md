# Mosque Silence

Native Android app that automatically silences the phone inside a 50 meter mosque radius, then restores the user's previous audio/DND state after exit.

## What is implemented

- Bundled UAE mosque list from `mosques_uae.json`.
- Custom mosque add by current GPS position or typed latitude/longitude.
- Separate setup page that re-checks permissions when returning from Android settings.
- Light and dark visual themes with a minimal mosque/silence app icon.
- Foreground background-location service with slower polling when far away and faster polling near mosques.
- Android DND/ringer state capture and restore.
- DND-aware restore logic: if DND was already on, DND is turned back on after leaving while the ringer is forced back to normal for the DND-on/ringer-on use case.

## Android limitation

Android does not let apps silently bypass Do Not Disturb controls. The app requests `Notification Policy Access`; once the user grants it, the service can set DND and ringer state reliably. Build/install the APK on a real Android phone to test the silencer behavior.

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```
