## Parent

#1 — MyFeed v1

## What to build

Wire Snap Camera Kit for real onto the CameraX front-camera feed, applying the single hardcoded Lens (ID from `BuildConfig.SNAP_LENS_ID`, token from `BuildConfig.SNAP_API_TOKEN`). The avatar renders to a surface and lip-syncs to the live microphone. This is the slice that turns the camera preview into the avatar.

This slice is **HITL** for two reasons:

1. **Credentials are an external dependency.** The Snap API token and Lens ID must be obtained by registering at kit.snapchat.com (registration/approval can take a day or two) and placed in `local.properties`. A human must supply these before the slice can be fully verified.
2. **Plan A concurrent-mic verification is a human decision gate.** The design assumes Snap Camera Kit and `MediaRecorder` can hold the microphone concurrently within the one app on the target device. This must be verified on the real device here, before Slice 5 is built on top. If concurrent capture fails, pivot to Plan B: a single `AudioRecord` owns the mic and routes samples to both Camera Kit and a manual AAC encoder. Do not build Slice 5 until this checkpoint passes (or Plan B is adopted).

## Acceptance criteria

- [ ] With valid Snap creds in `local.properties`, Camera Kit initializes and applies the hardcoded Lens to the front-camera feed
- [ ] The avatar renders live and lip-syncs to the microphone
- [ ] Concurrent-mic checkpoint verified on a real device: Camera Kit lip-sync and `MediaRecorder` mic capture run simultaneously without one starving the other — OR Plan B is adopted and documented
- [ ] The mic-sharing outcome (Plan A confirmed, or Plan B adopted) is recorded in an ADR under `docs/adr/`
- [ ] App still builds (Camera Kit guarded) when Snap creds are absent

## Blocked by

- #4 (Slice 3: CameraX front-camera preview)
