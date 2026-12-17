package com.ascend.app

import com.ascend.app.focus.FocusTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerStateTest {
    @Test
    fun runningTimerCatchesUpWhenScreenWasAway() {
        val initial = FocusTimerState(
            selectedMinutes = 25,
            remainingSeconds = 900,
            elapsedSeconds = 600,
            startedAt = 1_000L,
            running = true,
            lastUpdatedAt = 10_000L
        )

        val updated = initial.advanceTo(25_000L)

        assertEquals(885, updated.remainingSeconds)
        assertEquals(615, updated.elapsedSeconds)
        assertEquals(25_000L, updated.lastUpdatedAt)
    }

    @Test
    fun pausedTimerDoesNotAdvance() {
        val initial = FocusTimerState(
            selectedMinutes = 25,
            remainingSeconds = 500,
            elapsedSeconds = 1_000,
            startedAt = 1_000L,
            running = false,
            lastUpdatedAt = 10_000L
        )

        val updated = initial.advanceTo(900_000L)

        assertEquals(500, updated.remainingSeconds)
        assertEquals(1_000, updated.elapsedSeconds)
        assertFalse(updated.running)
    }

    @Test
    fun timerNeverGoesBelowZeroAndCapsAtSelectedDuration() {
        val initial = FocusTimerState(
            selectedMinutes = 5,
            remainingSeconds = 2,
            elapsedSeconds = 298,
            startedAt = 1_000L,
            running = true,
            lastUpdatedAt = 10_000L
        )

        val updated = initial.advanceTo(90_000L)

        assertEquals(0, updated.remainingSeconds)
        assertEquals(300, updated.elapsedSeconds)
        assertTrue(updated.running)
    }
}
