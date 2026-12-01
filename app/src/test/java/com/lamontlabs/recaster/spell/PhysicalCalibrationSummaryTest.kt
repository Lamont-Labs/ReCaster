package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class PhysicalCalibrationSummaryTest {
    @Test fun noEvidenceIsNotZeroAccuracy() {
        val summary = PhysicalCalibrationSummary(0, 0)
        assertNull(summary.observedSuccessRate)
        assertFalse(summary.hasMinimumSamples())
    }
    @Test fun mixedOutcomes() {
        val summary = PhysicalCalibrationSummary(10, 7)
        assertEquals(3, summary.misses)
        assertEquals(0.7, summary.observedSuccessRate!!, 0.000001)
        assertTrue(summary.hasMinimumSamples())
        assertFalse(summary.hasMinimumSamples(11))
    }
    @Test fun simulatedAttemptsNeverCount() {
        val training = Training(object : ProgressStore {
            private val data = mutableMapOf<Pair<String, PracticeSource>, PracticeStats>()
            override fun read(spell: String, source: PracticeSource) = data[spell to source] ?: PracticeStats()
            override fun write(spell: String, source: PracticeSource, stats: PracticeStats) {
                data[spell to source] = stats
            }
        })
        repeat(10) { training.record("Lumos", SpellMatch("Lumos", 1.0, true), PracticeSource.SIMULATED) }
        assertEquals(PhysicalCalibrationSummary(0, 0), PhysicalCalibrationSummary.read(training, "Lumos"))
        training.record("Lumos", null, PracticeSource.PHYSICAL)
        training.record("Lumos", SpellMatch("Lumos", 1.0, true), PracticeSource.PHYSICAL)
        assertEquals(PhysicalCalibrationSummary(2, 1), PhysicalCalibrationSummary.read(training, "Lumos"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun impossibleCountsRejected() { PhysicalCalibrationSummary(1, 2) }
}
