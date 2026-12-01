package com.lamontlabs.recaster.spell

import org.json.JSONArray
import org.json.JSONObject

object CalibrationEvidence {
    fun encode(records: List<CalibrationRecord>, exportedAt: Long): String {
        val sessions = JSONArray()
        records.forEach { record ->
            sessions.put(JSONObject().put("id", record.id).put("spell", record.target)
                .put("completedAtEpochMs", record.completedAt)
                .put("attempts", record.summary.attempts).put("successes", record.summary.successes)
                .put("misses", record.summary.misses)
                .put("observedSuccessRate", record.summary.observedSuccessRate ?: JSONObject.NULL))
        }
        val spells = JSONArray()
        records.groupBy { it.target }.toSortedMap().forEach { (target, history) ->
            val analytics = CalibrationAnalytics(history.map { it.summary })
            spells.put(JSONObject().put("spell", target).put("sessions", history.size)
                .put("attempts", analytics.total.attempts).put("successes", analytics.total.successes)
                .put("weightedSuccessRate", analytics.total.observedSuccessRate ?: JSONObject.NULL)
                .put("bestSessionRate", analytics.bestRate ?: JSONObject.NULL)
                .put("latestDeltaPercentagePoints", analytics.latestDelta?.times(100) ?: JSONObject.NULL))
        }
        return JSONObject().put("schemaVersion", 1).put("exportedAtEpochMs", exportedAt)
            .put("source", "completed physical practice sessions")
            .put("limitation", "Observed practice outcomes, not guaranteed recognition accuracy or independently verified evidence.")
            .put("sessionCount", records.size).put("sessions", sessions).put("perSpell", spells).toString(2)
    }
}
