## Parent

#1 — MyFeed v1

## What to build

The app skeleton and full permission flow. A single Jetpack Compose screen with the app title and one centered record button. Tapping record runs the permission sequence: request the runtime permissions (CAMERA, RECORD_AUDIO, and POST_NOTIFICATIONS only on API ≥ 33); if any is denied, show a toast and abort. If all are granted, check `Settings.canDrawOverlays()` and, if false, send the user to the system overlay-permission screen (the user re-taps record on return — no auto-resume). When everything is granted, `Log.d` "would start recording" and show a toast. No recording pipeline yet.

The `AndroidManifest.xml` declares all permissions (RECORD_AUDIO, CAMERA, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PROJECTION, FOREGROUND_SERVICE_CAMERA, SYSTEM_ALERT_WINDOW, POST_NOTIFICATIONS) and a placeholder `RecordingService` (foregroundServiceType `mediaProjection|camera`) to be implemented in a later slice. `build.gradle.kts` includes the Compose BOM, CameraX, and the Snap Camera Kit dependency (recent stable, with Snap's Maven repo), plus `BuildConfig.SNAP_API_TOKEN` and `BuildConfig.SNAP_LENS_ID` read from `local.properties` and defaulting to empty strings when absent. Application ID `com.myfeed.app`. README documents Snap token setup in `local.properties` and the exact `adb install` / `adb shell am start` commands. Builds and runs in Android Studio with no Snap credentials present.

This slice also lands the pure `PermissionState` module: given the grant states of CAMERA / RECORD_AUDIO / POST_NOTIFICATIONS(≥33) / overlay, it returns the next action (`RequestRuntime`, `LaunchOverlaySettings`, or `Proceed`), with unit tests covering the combinations including the API-level branch.

## Acceptance criteria

- [ ] Project opens in Android Studio and builds with an empty `local.properties` (no Snap creds)
- [ ] Single Compose screen shows the app title and one centered record button
- [ ] First record tap requests CAMERA + RECORD_AUDIO (+ POST_NOTIFICATIONS on API ≥ 33)
- [ ] Denying any runtime permission shows a toast and does not proceed
- [ ] When runtime perms are granted but overlay is not, tapping record opens the system overlay-permission screen
- [ ] With all permissions granted, tapping record logs "would start recording" and shows a toast
- [ ] Manifest declares all listed permissions and a placeholder `RecordingService` with foregroundServiceType `mediaProjection|camera`
- [ ] `BuildConfig.SNAP_API_TOKEN` and `BuildConfig.SNAP_LENS_ID` resolve from `local.properties`, defaulting to empty strings
- [ ] README lists Snap token setup and the adb install/launch commands
- [ ] `PermissionState` pure module exists with passing unit tests over the grant-state combinations

## Blocked by

None - can start immediately
