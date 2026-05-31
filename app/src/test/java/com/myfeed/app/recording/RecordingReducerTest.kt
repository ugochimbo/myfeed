package com.myfeed.app.recording

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingReducerTest {

    @Test
    fun `full happy path cycles Idle to Recording to Finalizing to Idle`() {
        var state = RecordingState.Idle
        state = RecordingReducer.reduce(state, RecordingEvent.Start)
        assertEquals(RecordingState.Recording, state)
        state = RecordingReducer.reduce(state, RecordingEvent.Stop)
        assertEquals(RecordingState.Finalizing, state)
        state = RecordingReducer.reduce(state, RecordingEvent.Finalized)
        assertEquals(RecordingState.Idle, state)
    }

    @Test
    fun `Stop while Idle is ignored`() {
        assertEquals(
            RecordingState.Idle,
            RecordingReducer.reduce(RecordingState.Idle, RecordingEvent.Stop),
        )
    }

    @Test
    fun `second Start while Recording is ignored`() {
        assertEquals(
            RecordingState.Recording,
            RecordingReducer.reduce(RecordingState.Recording, RecordingEvent.Start),
        )
    }

    @Test
    fun `Finalized while Recording is ignored`() {
        assertEquals(
            RecordingState.Recording,
            RecordingReducer.reduce(RecordingState.Recording, RecordingEvent.Finalized),
        )
    }

    @Test
    fun `Start while Finalizing is ignored`() {
        assertEquals(
            RecordingState.Finalizing,
            RecordingReducer.reduce(RecordingState.Finalizing, RecordingEvent.Start),
        )
    }
}
