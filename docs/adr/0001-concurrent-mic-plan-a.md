# 0001 — Concurrent microphone capture (Plan A)

- Status: Accepted (provisional — pending on-device verification, see below)
- Date: 2026-05-31

## Context

MyFeed records the screen with mic audio via `MediaRecorder` (`AudioSource.MIC`) while Snap
Camera Kit simultaneously consumes the microphone to drive the avatar's lip-sync. Both run
inside the same app process during a recording. It was an open question whether two consumers
can hold the mic concurrently on the target device, or whether one would starve the other.

Two options were identified up front:

- **Plan A — concurrent mic.** Let Camera Kit and `MediaRecorder` each open the mic
  independently and assume the platform/device arbitrates sharing. Simplest: no custom audio
  plumbing; each component uses its own audio path.
- **Plan B — single owner.** A single `AudioRecord` owns the mic and fans samples out to both
  Camera Kit (as an audio input) and a manual AAC encoder feeding the muxer. Significantly more
  code and a manual encode/mux path we otherwise avoid (see the collapsed-pipeline decision).

## Decision

Adopt **Plan A**. The avatar and recording each use the mic directly; no shared `AudioRecord`.

This keeps the recording pipeline collapsed to `MediaProjection` → `MediaRecorder` with Camera
Kit as an independent consumer, avoiding the manual-encode complexity of Plan B.

## Verification gate

This decision is **provisional until verified on a real device**: start a recording with the
avatar active and confirm that lip-sync and mic capture both work simultaneously, and that the
saved MP4 contains intelligible mic audio. If concurrent capture fails (one side gets silence or
errors), pivot to **Plan B** and supersede this ADR.

## Consequences

- No custom audio code while Plan A holds — the simplest path.
- If Plan A fails verification, Plan B is a non-trivial pivot (manual `AudioRecord` + AAC encode
  + mux), but the boundary is contained to the audio source; the rest of the pipeline is unaffected.
