package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class ActiveCalibrationRestoreTest {
    @Test fun restoredSessionContinuesOriginalProgress() {
        val session = CalibrationSession.restoreActive("Lumos", 3, "original", PhysicalCalibrationSummary(2, 1))
        assertEquals("original", session.id)
        assertEquals(1, session.remaining)
        assertTrue(session.record(PhysicalPracticeResult("Lumos", PracticeStats(3, 2), true, false)))
        assertEquals(CalibrationSessionState.COMPLETED, session.state)
        assertEquals(PhysicalCalibrationSummary(3, 2), session.summary)
        assertFalse(session.record(PhysicalPracticeResult("Lumos", PracticeStats(4, 3), true, false)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCompletedProgressAsActive() {
        CalibrationSession.restoreActive("Lumos", 2, "original", PhysicalCalibrationSummary(2, 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingIdentity() {
        CalibrationSession.restoreActive("Lumos", 2, "", PhysicalCalibrationSummary(1, 1))
    }
}
