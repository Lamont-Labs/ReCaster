package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class CalibrationAnalyticsTest {
    @Test fun weightsByAttemptsRatherThanSessionCount() {
        val a = CalibrationAnalytics(listOf(PhysicalCalibrationSummary(2, 2), PhysicalCalibrationSummary(8, 4)))
        assertEquals(0.6, a.total.observedSuccessRate!!, 0.000001)
        assertEquals(1.0, a.bestRate!!, 0.000001)
        assertEquals(-0.5, a.latestDelta!!, 0.000001)
    }
    @Test fun emptyHistoryHasNoRateOrDelta() {
        val a = CalibrationAnalytics(emptyList())
        assertNull(a.total.observedSuccessRate)
        assertNull(a.bestRate)
        assertNull(a.latestDelta)
    }
    @Test fun singleSessionHasNoDelta() {
        assertNull(CalibrationAnalytics(listOf(PhysicalCalibrationSummary(10, 8))).latestDelta)
    }
}
