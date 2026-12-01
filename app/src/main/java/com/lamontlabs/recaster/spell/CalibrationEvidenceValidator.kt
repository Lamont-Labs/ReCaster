package com.lamontlabs.recaster.spell

import org.json.JSONObject

object CalibrationEvidenceValidator {
    fun validate(envelope: String): Boolean = runCatching {
        require(CalibrationEvidence.verify(envelope))
        val report = JSONObject(JSONObject(envelope).getString("payload"))
        require(report.getInt("schemaVersion") == 1)
        val exportedAt = report.getLong("exportedAtEpochMs")
        require(exportedAt >= 0)
        val sessions = report.getJSONArray("sessions")
        require(sessions.length() <= 200 && report.getInt("sessionCount") == sessions.length())
        val ids = mutableSetOf<String>()
        val records = (0 until sessions.length()).map { index ->
            val item = sessions.getJSONObject(index)
            val id = item.getString("id")
            require(id.isEmpty() || ids.add(id))
            val target = item.getString("spell")
            require(SpellCatalog.find(target) != null)
            val time = item.getLong("completedAtEpochMs")
            require(time in 0..exportedAt)
            val summary = PhysicalCalibrationSummary(item.getInt("attempts"), item.getInt("successes"))
            require(summary.attempts in 1..100)
            CalibrationRecord(target, time, summary, id)
        }
        val expected = JSONObject(CalibrationEvidence.encode(records, exportedAt))
        // Recompute every exported field, including rates, counts and comparisons.
        require(expected.similar(report))
        true
    }.getOrDefault(false)
}
