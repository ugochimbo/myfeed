## Parent

#1 — MyFeed v1

## What to build

Screen recording with mic audio to an MP4 — the first demoable artifact. Tapping record now triggers the `MediaProjection` consent dialog, then starts the foreground `RecordingService` (foregroundServiceType `mediaProjection`, with its notification). The service creates a `VirtualDisplay` that renders into a `MediaRecorder` surface; `MediaRecorder` is configured with `VideoSource.SURFACE`, `AudioSource.MIC`, H.264 + AAC, 30fps, and the device screen resolution, and writes directly to an MP4. The app minimizes after recording starts. Stopping (via the app for now — the bubble tap arrives in Slice 5) finalizes the file as `myfeed_<timestamp>.mp4` in the app's external files dir, shows a "Saved" toast, and cleans up any temp files. No camera and no overlay in this slice.

This slice lands the pure `OutputNaming` module (given a clock → `myfeed_<timestamp>.mp4` and the resolved external-files path) and the pure `RecordingState` reducer (`Idle → Recording → Finalizing → Idle`, including the stop transition), both with unit tests.

## Acceptance criteria

- [ ] Tapping record shows the MediaProjection consent dialog and, on accept, begins recording
- [ ] A foreground service runs with a visible notification during recording (foregroundServiceType `mediaProjection`)
- [ ] Recording captures the screen at device resolution, 30fps, H.264 video + AAC audio from the mic
- [ ] Stopping produces a playable `myfeed_<timestamp>.mp4` in the app's external files dir with synced screen video and mic audio
- [ ] A "Saved" toast appears on success and temp files are removed
- [ ] App minimizes after recording starts
- [ ] `OutputNaming` and `RecordingState` pure modules exist with passing unit tests

## Blocked by

- #2 (Slice 1: App skeleton + permission flow)
