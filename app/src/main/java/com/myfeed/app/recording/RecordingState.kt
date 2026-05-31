package com.myfeed.app.recording

/** The lifecycle of a single recording. */
enum class RecordingState { Idle, Recording, Finalizing }

/** Events that drive [RecordingReducer]. */
sealed interface RecordingEvent {
    /** User accepted screen capture; begin recording. */
    data object Start : RecordingEvent

    /** User stopped; flush and finalize the file. */
    data object Stop : RecordingEvent

    /** Finalization finished; back to idle. */
    data object Finalized : RecordingEvent
}

/**
 * Pure state machine: `Idle -> Recording -> Finalizing -> Idle`. Events that don't apply to
 * the current state are ignored (the state is returned unchanged), so the service can use this
 * to reject e.g. a second Start while already Recording.
 */
object RecordingReducer {
    fun reduce(state: RecordingState, event: RecordingEvent): RecordingState = when (state) {
        RecordingState.Idle ->
            if (event is RecordingEvent.Start) RecordingState.Recording else state
        RecordingState.Recording ->
            if (event is RecordingEvent.Stop) RecordingState.Finalizing else state
        RecordingState.Finalizing ->
            if (event is RecordingEvent.Finalized) RecordingState.Idle else state
    }
}
