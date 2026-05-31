## Parent

#1 — MyFeed v1

## What to build

The overlay bubble and full end-to-end capture. When recording starts, the `RecordingService` adds a `TYPE_APPLICATION_OVERLAY` window: a fixed 160px-diameter circle, bottom-right, 24px margin from the edges, hosting the live Snap avatar render surface (from Slice 4). The app minimizes and the bubble floats over whatever the user scrolls. Tapping the bubble stops recording.

Because `MediaProjection` captures the app's own overlay window along with the rest of the screen (the collapsed-pipeline decision), the recording from Slice 2 now contains the avatar bubble already composited in at the exact hardcoded size and position. No separate avatar encode and no post-recording OpenGL pass. On stop, the service finalizes `myfeed_<timestamp>.mp4`, shows the "Saved" toast, removes the overlay, and cleans up. This completes the full user flow: tap record → scroll and talk with avatar in corner → tap bubble → upload-ready MP4.

The foreground service runs with type `mediaProjection|camera` (it now also drives the camera via Camera Kit).

## Acceptance criteria

- [ ] On record start, a 160px circular overlay bubble appears bottom-right with 24px margin, showing the live avatar
- [ ] The app minimizes and the bubble stays fixed (no drag/resize/reposition) over other apps
- [ ] Tapping the bubble stops recording
- [ ] The finalized MP4 contains the screen with the avatar bubble composited in at the fixed position, plus mic audio
- [ ] "Saved" toast appears, the overlay is removed, and temp files are cleaned up
- [ ] Foreground service uses type `mediaProjection|camera` and runs with a notification throughout
- [ ] Full flow verified on a real device end-to-end

## Blocked by

- #3 (Slice 2: Screen + mic → MP4)
- #5 (Slice 4: Wire Snap Camera Kit + mic checkpoint)
