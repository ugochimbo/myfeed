## Parent

#1 — MyFeed v1

## What to build

Front-camera preview via CameraX — groundwork for the avatar. Bind the CameraX front camera to a preview surface shown in-app so the live camera feed is visible. This proves camera permission, lifecycle binding, and the preview surface plumbing that Snap Camera Kit will later consume. No Snap, no recording integration, no overlay in this slice.

The preview is a temporary in-app verification surface; it does not need to be wired into the recording pipeline (the avatar is captured later via the on-screen overlay bubble, per the collapsed-pipeline decision).

## Acceptance criteria

- [ ] CameraX binds the front camera to a preview surface using the app's existing CAMERA permission
- [ ] The live front-camera feed is visible in-app
- [ ] Camera starts and stops cleanly with the screen/activity lifecycle (no leaked camera handle)
- [ ] Builds and runs with no Snap credentials present

## Blocked by

- #2 (Slice 1: App skeleton + permission flow)
