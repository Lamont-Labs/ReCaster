package com.lamontlabs.recaster.spell

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CalibrationRecord(val target: String, val completedAt: Long, val summary: PhysicalCalibrationSummary, val id: String = "")

class CalibrationHistory(private val preferences: SharedPreferences) {
    fun integrityStatus(): String = runCatching {
        if (preferences.getInt("schema_version", 1) != 1) return "unsupported_schema"
        val array = JSONArray(preferences.getString("sessions", "[]") ?: "[]")
        if (read().size != array.length()) "invalid_or_excess_records" else "valid"
    }.getOrDefault("malformed_storage")

    fun read(): List<CalibrationRecord> {
        if (runCatching { preferences.getInt("schema_version", 1) }.getOrNull() != 1) return emptyList()
        val array = runCatching { JSONArray(preferences.getString("sessions", "[]") ?: "[]") }.getOrElse { return emptyList() }
        return (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                CalibrationRecord(item.getString("target"), item.getLong("completedAt"),
                    PhysicalCalibrationSummary(item.getInt("attempts"), item.getInt("successes")), item.optString("id"))
            }.getOrNull()
        }.takeLast(200)
    }

    fun append(session: CalibrationSession, completedAt: Long): Boolean {
        if (session.state != CalibrationSessionState.COMPLETED) return false
        if (runCatching { preferences.getInt("schema_version", 1) }.getOrNull() != 1) return false
        // Preserve malformed payloads rather than silently replacing stored evidence.
        if (runCatching { JSONArray(preferences.getString("sessions", "[]") ?: "[]") }.isFailure) return false
        val existing = read()
        if (existing.any { it.id == session.id }) return true
        val records = (existing + CalibrationRecord(session.target, completedAt, session.summary, session.id)).takeLast(200)
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().put("target", record.target).put("completedAt", record.completedAt)
                .put("id", record.id).put("attempts", record.summary.attempts).put("successes", record.summary.successes))
        }
        return preferences.edit().putInt("schema_version", 1).putString("sessions", array.toString()).commit()
    }
}
