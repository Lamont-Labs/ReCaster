package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class CalibrationSaveRecoveryTest {
    private fun completed() = CalibrationSession.start("Lumos", 1).also {
        it.record(PhysicalPracticeResult("Lumos", PracticeStats(1, 1), true, false))
    }

    @Test fun retryPreservesOriginalSessionAndTime() {
        val calls = mutableListOf<Pair<String, Long>>()
        val recovery = CalibrationSaveRecovery { session, time ->
            calls.add(session.id to time)
            calls.size > 1
        }
        val session = completed()
        assertFalse(recovery.submit(session, 123))
        assertTrue(recovery.hasPending)
        assertFalse(recovery.submit(completed(), 456))
        assertTrue(recovery.retry())
        assertFalse(recovery.hasPending)
        assertEquals(listOf(session.id to 123L, session.id to 123L), calls)
        assertFalse(recovery.retry())
    }

    @Test fun exceptionRetainsPendingSession() {
        var fail = true
        val recovery = CalibrationSaveRecovery { _, _ ->
            if (fail) error("Storage unavailable")
            true
        }
        assertFalse(recovery.submit(completed(), 1))
        assertTrue(recovery.hasPending)
        fail = false
        assertTrue(recovery.retry())
    }

    @Test fun rejectsIncompleteSession() {
        val recovery = CalibrationSaveRecovery { _, _ -> error("Unexpected write") }
        assertFalse(recovery.submit(CalibrationSession.start("Lumos"), 1))
        assertFalse(recovery.hasPending)
    }
}
