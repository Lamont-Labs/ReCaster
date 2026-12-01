package com.lamontlabs.recaster.spell

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CalibrationEvidenceValidatorTest {
    private fun report() = JSONObject(CalibrationEvidence.encode(
        listOf(CalibrationRecord("Lumos", 100, PhysicalCalibrationSummary(10, 7), "one")), 200))

    private fun valid(report: JSONObject) =
        CalibrationEvidenceValidator.validate(CalibrationEvidence.seal(report.toString()))

    @Test fun acceptsConsistentReport() { assertTrue(valid(report())) }

    @Test fun rejectsRehashedFalseRate() {
        val item = report()
        item.getJSONArray("perSpell").getJSONObject(0).put("weightedSuccessRate", 1.0)
        assertFalse(valid(item))
    }

    @Test fun rejectsImpossibleCounts() {
        val item = report()
        item.getJSONArray("sessions").getJSONObject(0).put("successes", 11)
        assertFalse(valid(item))
    }

    @Test fun rejectsUnsupportedSchema() { assertFalse(valid(report().put("schemaVersion", 2))) }

    @Test fun rejectsFutureSession() {
        val item = report()
        item.getJSONArray("sessions").getJSONObject(0).put("completedAtEpochMs", 201)
        assertFalse(valid(item))
    }

    @Test fun rejectsIncorrectSessionCount() { assertFalse(valid(report().put("sessionCount", 2))) }
}
