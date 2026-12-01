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
    @Test fun recommendationsReflectLifecycleAndOutcomes() {
        val active = CalibrationSession.start("Lumos", 2)
        assertTrue(active.recommendation.contains("remaining"))
        active.record(result(false))
        active.cancel()
        assertTrue(active.recommendation.contains("partial"))
        val failed = CalibrationSession.start("Lumos", 1)
        failed.record(result(false))
        assertTrue(failed.recommendation.contains("reference"))
        val mixed = CalibrationSession.start("Lumos", 2)
        mixed.record(result(true))
        mixed.record(result(false))
        assertTrue(mixed.recommendation.contains("missed"))
        val perfect = CalibrationSession.start("Lumos", 1)
        perfect.record(result(true))
        assertTrue(perfect.recommendation.contains("varied"))
    }

    @Test fun physicalPracticeRearmingCompletesSessionWithoutCountingDuplicateFinish() {
        val training = Training(object : ProgressStore {
            private val data = mutableMapOf<Pair<String, PracticeSource>, PracticeStats>()
            override fun read(spell: String, source: PracticeSource) = data[spell to source] ?: PracticeStats()
            override fun write(spell: String, source: PracticeSource, stats: PracticeStats) {
                data[spell to source] = stats
            }
        })
        val practice = PhysicalPractice(training)
        val session = CalibrationSession.start("Lumos", 2)
        practice.arm(session.target)
        assertTrue(session.record(practice.finish(SpellMatch("Lumos", 1.0, true))!!))
        assertNull(practice.finish(null))
        practice.arm(session.target)
        assertTrue(session.record(practice.finish(null)!!))
        assertEquals(CalibrationSessionState.COMPLETED, session.state)
        assertEquals(PhysicalCalibrationSummary(2, 1), session.summary)
        assertEquals(PracticeStats(2, 1), training.stats("Lumos", PracticeSource.PHYSICAL))
        assertEquals(PracticeStats(), training.stats("Lumos", PracticeSource.SIMULATED))
    }
}
