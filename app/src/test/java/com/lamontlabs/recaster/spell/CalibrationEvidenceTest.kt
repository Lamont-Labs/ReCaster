package com.lamontlabs.recaster.spell

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CalibrationEvidenceTest {
    @Test fun exportsSessionsAndWeightedAnalytics() {
        val records = listOf(
            CalibrationRecord("Lumos", 100, PhysicalCalibrationSummary(2, 2), "first"),
            CalibrationRecord("Lumos", 200, PhysicalCalibrationSummary(8, 4), "second")
        )
        val report = JSONObject(CalibrationEvidence.encode(records, 300))
        assertEquals(1, report.getInt("schemaVersion"))
        assertEquals(300L, report.getLong("exportedAtEpochMs"))
        assertEquals(2, report.getInt("sessionCount"))
        val second = report.getJSONArray("sessions").getJSONObject(1)
        assertEquals("second", second.getString("id"))
        assertEquals(4, second.getInt("misses"))
        val analytics = report.getJSONArray("perSpell").getJSONObject(0)
        assertEquals(0.6, analytics.getDouble("weightedSuccessRate"), 0.000001)
        assertEquals(1.0, analytics.getDouble("bestSessionRate"), 0.000001)
        assertEquals(-50.0, analytics.getDouble("latestDeltaPercentagePoints"), 0.000001)
    }

    @Test fun emptyHistoryProducesExplicitEmptyReport() {
        val report = JSONObject(CalibrationEvidence.encode(emptyList(), 1))
        assertEquals(0, report.getInt("sessionCount"))
        assertEquals(0, report.getJSONArray("sessions").length())
        assertEquals(0, report.getJSONArray("perSpell").length())
    }

    @Test fun singleSessionHasNullComparison() {
        val report = JSONObject(CalibrationEvidence.encode(listOf(
            CalibrationRecord("Lumos", 1, PhysicalCalibrationSummary(10, 7))
        ), 2))
        assertTrue(report.getJSONArray("perSpell").getJSONObject(0).isNull("latestDeltaPercentagePoints"))
    }
    @Test fun checksumDetectsPayloadChanges() {
        val payload = CalibrationEvidence.encode(emptyList(), 1)
        val sealed = CalibrationEvidence.seal(payload)
        assertTrue(CalibrationEvidence.verify(sealed))
        val altered = JSONObject(sealed).put("payload", payload + " ")
        assertFalse(CalibrationEvidence.verify(altered.toString()))
    }

    @Test fun rejectsInvalidEnvelopeAndAlgorithm() {
        assertFalse(CalibrationEvidence.verify("broken"))
        val sealed = JSONObject(CalibrationEvidence.seal("test"))
        assertFalse(CalibrationEvidence.verify(sealed.put("algorithm", "MD5").toString()))
    }
}
