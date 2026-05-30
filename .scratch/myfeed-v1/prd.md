## Problem Statement

I make reaction content for my socials. To do that I need a video that shows whatever I'm scrolling on my phone (TikTok, Instagram, etc.) with my animated Snap avatar lip-syncing to my voice in the corner. Today there's no single tool that records my screen, overlays a live avatar driven by my voice, and hands me a finished MP4 I can upload manually. Stitching this together by hand after the fact is slow and kills the spontaneity of a reaction.

## Solution

A personal Android app, **MyFeed**, with one button. I tap record, the app gets out of the way, and a fixed circular bubble showing my Snap Camera Kit avatar appears bottom-right while I scroll and talk. The avatar lip-syncs to my voice live. I tap the bubble to stop, and an MP4 is saved to the app's external files directory, ready for me to open and upload manually.

Crucially, the recording captures the screen *with the bubble already composited in by the OS* — Android's `MediaProjection` captures the app's `TYPE_APPLICATION_OVERLAY` window along with everything else on screen. The bubble's on-screen size and position are identical to what I want in the output, so no separate avatar encode and no post-recording compositing pass are needed. One screen video stream plus one mic audio stream are muxed into a single MP4 by `MediaRecorder`.

Rough and ugly is fine. Simple and minimal is the explicit goal. No settings, no editing, no sharing, no error UI beyond toasts.

## User Stories

1. As a content creator, I want a single record button on the app's only screen, so that I can start without navigating any menus.
2. As a first-time user, I want the app to request `CAMERA`, `RECORD_AUDIO`, and (on Android 13+) `POST_NOTIFICATIONS` when I first tap record, so that the recording pipeline has what it needs.
3. As a first-time user, I want the app to send me to the system overlay-permission screen if "draw over other apps" isn't granted, so that the floating bubble can appear.
4. As a user who just granted the overlay permission, I want to return to the app and tap record again to proceed, so that the flow is predictable (no surprise auto-start).
5. As a user who denies a required permission, I want a toast telling me and the recording not to start, so that I'm not left with a half-broken session.
6. As a content creator, I want the app to minimize after I start recording, so that I can immediately scroll the social app I'm reacting to.
7. As a content creator, I want a circular bubble pinned to the bottom-right showing my live Snap avatar, so that my reaction face is in frame while I scroll.
8. As a content creator, I want the avatar to lip-sync to my voice in real time, so that the reaction looks natural.
9. As a content creator, I want the bubble to stay at a fixed size and position, so that every video has a consistent look without me fiddling.
10. As a content creator, I want to tap the bubble to stop recording, so that I can end the take without finding the app again.
11. As a content creator, I want the finished video to already contain the avatar bubble composited in, so that the file is upload-ready with no editing.
12. As a content creator, I want both the screen and my mic audio in the final MP4, so that my narration is on the video.
13. As a content creator, I want a "Saved" toast when the file is written, so that I know the take succeeded.
14. As a content creator, I want files named `myfeed_<timestamp>.mp4` in a predictable folder, so that I can find the latest take quickly.
15. As a content creator, I want temp files cleaned up after a save, so that the app doesn't fill my storage.
16. As a content creator, I want the recording to match my screen resolution at 30fps, so that the output looks like my actual screen.
17. As a developer, I want the Snap API token and Lens ID supplied via `local.properties` → `BuildConfig`, so that secrets aren't committed.
18. As a developer, I want the app to build and run without Snap credentials present, so that I can verify the foundation and the screen/audio layers before Snap Camera Kit registration is approved.
19. As a developer, I want a foreground service with the correct `mediaProjection` and `camera` service types and a notification, so that recording survives the app being backgrounded on Android 14.
20. As a developer, I want the app structured as small pure modules behind framework shells, so that the permission logic, file naming, and recording state machine can be unit-tested in isolation.
21. As a developer, I want each capability added as an independently installable layer, so that I can verify each on-device before building the next and avoid compounding bugs.
22. As a developer, I want to verify on my real device that Snap Camera Kit and `MediaRecorder` can hold the mic concurrently as early as the Snap-wiring layer, so that I find any mic contention before building more on top of it.

## Implementation Decisions

**Architecture — collapsed pipeline.** `MediaProjection` captures the app's own `TYPE_APPLICATION_OVERLAY` bubble along with the rest of the screen. Because the on-screen bubble's size and position are exactly what's wanted in the output, the originally-specced separate avatar encode (file B) and OpenGL post-compose pass are *eliminated*. The final pipeline is: one screen video stream + one mic audio stream → one MP4. This supersedes the PRD's original "temp files A/B/C/D + OpenGL composition" design.

**Encoder — `MediaRecorder`.** Because the job is now one video + one audio stream into MP4, `MediaRecorder` is used instead of `MediaCodec` + `MediaMuxer`. `MediaProjection`'s `VirtualDisplay` renders into `MediaRecorder.getSurface()`; `MediaRecorder` is configured with `VideoSource.SURFACE`, `AudioSource.MIC`, H.264, AAC, 30fps, and screen resolution, and handles A/V sync and MP4 muxing in one component. This supersedes the PRD's locked `MediaCodec` + `MediaMuxer` choice.

**Microphone — Plan A (concurrent capture).** Snap Camera Kit reads the live mic to drive avatar lip-sync; `MediaRecorder` reads the mic for the audio track. Both run concurrently within the one app, assuming Android 31+ allows it. This is the single highest integration risk and must be verified on the real device at the Snap-wiring layer. If concurrent capture fails on the target device, the fallback (deferred, not built now) is Plan B: a single `AudioRecord` owns the mic and routes samples to both Camera Kit and a manual AAC encoder. Plan A is a strict subset of Plan B's effort, so choosing it loses nothing.

**One foreground service — `RecordingService`.** A single foreground service declared with `foregroundServiceType="mediaProjection|camera"` orchestrates the three framework shells (screen recorder, avatar session, bubble overlay) and posts the required notification. No separate overlay service. (In the skeleton this is a placeholder class referenced by the manifest only.)

**Permissions flow.** On record tap: request `CAMERA` + `RECORD_AUDIO` + (`POST_NOTIFICATIONS` only on API ≥ 33) via the runtime flow. If any is denied → toast + abort, no rationale dialog. If all granted, check `Settings.canDrawOverlays()`; if false, launch `ACTION_MANAGE_OVERLAY_PERMISSION` and the user re-taps record on return (no activity-result auto-resume). When everything is granted, proceed.

**Configuration.** `applicationId` / base package is `com.myfeed.app`. `BuildConfig.SNAP_API_TOKEN` and `BuildConfig.SNAP_LENS_ID` are read from `local.properties` and default to empty strings when absent, so the project compiles and runs without Snap credentials. The Snap Camera Kit Gradle dependency is pinned to a recent stable version (with Snap's Maven repository added); the version is bumped as needed.

**Hardcoded values (not parameterized).** Bubble 160px diameter, bottom-right, 24px margin. Output folder = app's external files dir, filename `myfeed_<timestamp>.mp4`. Resolution matches device screen, 30fps. Stop = tap the bubble.

**Build path.** Android Studio is the primary build/run path; it materializes the Gradle wrapper jar on first open. All other Gradle files, sources, and the `gradlew` script are generated. The README documents the Snap token setup and the exact `adb install` / `adb shell am start` commands.

**Modules.**

*Pure (no Android framework dependency, unit-testable):*
- `PermissionState` — decision logic. Given the grant states of CAMERA / RECORD_AUDIO / POST_NOTIFICATIONS(≥33) / overlay, returns the next action: `RequestRuntime`, `LaunchOverlaySettings`, or `Proceed`.
- `OutputNaming` — given a clock/timestamp, produces the `myfeed_<timestamp>.mp4` filename and resolves the external-files output path.
- `RecordingState` — reducer/state machine: `Idle → Recording → Finalizing → Idle`, including the tap-to-stop transition.

*Framework shells (thin wrappers; verified on-device, not unit-tested):*
- `ScreenRecorder` — wraps `MediaProjection` → `VirtualDisplay` → `MediaRecorder`. Interface: `start(projectionData, file)` / `stop()`.
- `AvatarSession` — wraps Snap Camera Kit: CameraX front-camera input → hardcoded Lens → render `Surface`. Interface: `start(surface)` / `stop()`.
- `BubbleOverlay` — `WindowManager` `TYPE_APPLICATION_OVERLAY` view, 160px circle bottom-right 24px margin, hosts the avatar render surface. Interface: `show(onTap)` / `hide()`.
- `RecordingService` — foreground service orchestrating the three shells + notification.

**Layered delivery roadmap (each independently installable & verified before the next).**
1. Skeleton: single Compose record screen, manifest with all permissions + `RecordingService` placeholder, build config, README.
2. `MediaProjection` + `MediaRecorder` → screen-only MP4 with mic audio (no camera, no overlay).
3. CameraX front-camera preview in-app.
4. Wire Snap Camera Kit onto the camera feed with the real Lens — **Plan A concurrent-mic checkpoint verified here.**
5. Bubble overlay service showing the live avatar; tap-to-stop → finalize MP4 and clean up.

## Testing Decisions

A good test here verifies **external behavior, not implementation details** — it exercises a module's public interface and asserts on its outputs/transitions, not on internal calls. Tests target only the three pure modules, in line with the minimal, vibe-coded ethos; the framework shells are verified manually on-device at each roadmap layer.

- `PermissionState` — table-driven tests over the combinations of CAMERA / RECORD_AUDIO / POST_NOTIFICATIONS(≥33) / overlay grant states, asserting the returned next action. Include the API-level branch (POST_NOTIFICATIONS irrelevant below 33).
- `OutputNaming` — given a fixed clock, assert the produced filename matches `myfeed_<timestamp>.mp4` and the resolved path is under the external files dir.
- `RecordingState` — assert each valid transition (`Idle → Recording`, `Recording → Finalizing` on tap-to-stop, `Finalizing → Idle`) and that invalid transitions are rejected/ignored.

These are plain local JVM unit tests (no instrumentation, no device). There is no prior art — this is a greenfield repo; these establish the pattern. Instrumented/device tests for the shells are explicitly **out of scope**.

## Out of Scope

- The originally-specced separate avatar encode (file B) and OpenGL ES post-recording composition pass — eliminated by the collapsed-pipeline decision.
- `MediaCodec` / `MediaMuxer` hand-rolled encoding — replaced by `MediaRecorder` (unless Plan B mic fallback forces a manual AAC path later).
- Bubble drag, resize, or repositioning.
- Lens picker or multiple Lenses (one hardcoded Lens only).
- Pause/resume.
- Device/system audio capture (mic only).
- Settings screen, share sheet, editing, captions, transitions.
- Error recovery beyond toasts.
- iOS, Play Store readiness, analytics, accounts.
- Instrumented/on-device automated tests for the framework shells.
- Plan B (single-capture mic routing) — designed as a fallback but not built unless the Plan A checkpoint fails.

## Further Notes

- **Snap registration is a long-lead dependency.** Registering at kit.snapchat.com and getting the API token + Lens ID can take a day or two for approval. Layers 1–3 of the roadmap can be built and verified without credentials (empty-string `BuildConfig` defaults); layer 4 (Snap wiring) is the first that needs them.
- **The mic concurrency checkpoint is the project's main risk gate.** Don't build layer 5 on top of layer 4 until concurrent Camera Kit + `MediaRecorder` mic capture is confirmed on the actual target device.
- **Tracker setup is not yet scaffolded.** `docs/agents/` and the `## Agent skills` block don't exist in this repo. Run `/setup-matt-pocock-skills` to wire up the other engineering skills (`to-issues`, `triage`, etc.) for ongoing work; this PRD is being published directly to GitHub Issues with a freshly-created `ready-for-agent` label.
