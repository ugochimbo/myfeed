# MyFeed

Personal Android app that screen-records with a live Snap Camera Kit avatar bubble
composited in by the OS, producing an upload-ready MP4. See `.scratch/myfeed-v1/prd.md`
and GitHub issue [#1](https://github.com/ugochimbo/myfeed/issues/1) for the v1 spec.

This is the **Slice 1** skeleton: a single Compose screen with a Record button that runs
the full permission flow (runtime permissions → overlay permission). No recording
pipeline yet — see the slice issues for what comes next.

## Requirements

- Android Studio (recent stable) with JDK 17
- Android SDK platform 34/35 (Studio installs these on first sync)
- A device or emulator on Android 12 (API 31) or newer

## Snap Camera Kit credentials

The Snap API token and Lens ID are read from `local.properties` (which is **not** committed)
and exposed via `BuildConfig`. They default to empty strings, so the project **builds and
runs without them** — they are only needed once the avatar is wired up in Slice 4.

Register at [kit.snapchat.com](https://kit.snapchat.com) to obtain them, then add to
`local.properties`:

```properties
SNAP_API_TOKEN=your-api-token
SNAP_LENS_ID=your-lens-id
SNAP_LENS_GROUP_ID=your-lens-group-id
```

The Lens ID **and** its Lens Group ID both come from the My Lenses site — Camera Kit needs both
to resolve a single Lens. When any of the three values is absent the app still builds and runs,
falling back to a plain front-camera preview (no avatar).

## Build, install, run

```bash
# Build the debug APK
./gradlew assembleDebug

# Install on a connected device/emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Launch the app
adb shell am start -n com.myfeed.app/.MainActivity
```

## Tests

The pure permission-decision logic has JVM unit tests:

```bash
./gradlew test
```
