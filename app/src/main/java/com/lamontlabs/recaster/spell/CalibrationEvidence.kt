package com.lamontlabs.recaster.spell

import org.json.JSONArray
import org.json.JSONObject

object CalibrationEvidence {
    private fun digest(payload: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }

    fun seal(payload: String): String = JSONObject()
        .put("envelopeVersion", 1).put("algorithm", "SHA-256")
        .put("payload", payload).put("checksum", digest(payload)).toString(2)

    fun verify(envelope: String): Boolean = runCatching {
        val item = JSONObject(envelope)
        item.getInt("envelopeVersion") == 1 && item.getString("algorithm") == "SHA-256" &&
            java.security.MessageDigest.isEqual(
                digest(item.getString("payload")).toByteArray(Charsets.UTF_8),
                item.getString("checksum").toByteArray(Charsets.UTF_8))
    }.getOrDefault(false)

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
