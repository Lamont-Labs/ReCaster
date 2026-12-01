package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class CalibrationSessionTest {
    private fun result(success: Boolean, target: String = "Lumos") =
        PhysicalPracticeResult(target, PracticeStats(50, 30), success, false)

    @Test fun countsSessionOutcomesNotLifetimeTotals() {
        val session = CalibrationSession.start("Lumos", 3)
        assertTrue(session.record(result(true)))
        assertTrue(session.record(result(false)))
        assertEquals(PhysicalCalibrationSummary(2, 1), session.summary)
        assertEquals(1, session.remaining)
        assertEquals(CalibrationSessionState.ACTIVE, session.state)
        assertTrue(session.record(result(true)))
        assertEquals(PhysicalCalibrationSummary(3, 2), session.summary)
        assertEquals(CalibrationSessionState.COMPLETED, session.state)
        assertFalse(session.record(result(true)))
        assertEquals(0, session.remaining)
    }

    @Test fun unrelatedTargetDoesNotCount() {
        val session = CalibrationSession.start("Lumos")
        assertFalse(session.record(result(true, "Nox")))
        assertEquals(0, session.summary.attempts)
    }

    @Test fun cancellationPreservesEvidenceAndStopsRecording() {
        val session = CalibrationSession.start("Lumos")
        session.record(result(false))
        session.cancel()
        assertFalse(session.record(result(true)))
        assertEquals(PhysicalCalibrationSummary(1, 0), session.summary)
        assertEquals(CalibrationSessionState.CANCELLED, session.state)
    }

    @Test fun completedSessionCannotBeCancelled() {
        val session = CalibrationSession.start("Lumos", 1)
        session.record(result(true))
        session.cancel()
        assertEquals(CalibrationSessionState.COMPLETED, session.state)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidGoalRejected() { CalibrationSession.start("Lumos", 0) }

    @Test(expected = IllegalArgumentException::class)
    fun unknownTargetRejected() { CalibrationSession.start("unknown") }
}
