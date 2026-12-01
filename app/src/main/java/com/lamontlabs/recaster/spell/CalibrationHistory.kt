package com.lamontlabs.recaster.spell

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CalibrationRecord(val target: String, val completedAt: Long, val summary: PhysicalCalibrationSummary)

class CalibrationHistory(private val preferences: SharedPreferences) {
    fun read(): List<CalibrationRecord> {
        val array = runCatching { JSONArray(preferences.getString("sessions", "[]") ?: "[]") }.getOrElse { return emptyList() }
        return (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                CalibrationRecord(item.getString("target"), item.getLong("completedAt"),
                    PhysicalCalibrationSummary(item.getInt("attempts"), item.getInt("successes")))
            }.getOrNull()
        }.takeLast(200)
    }

    fun append(session: CalibrationSession, completedAt: Long): Boolean {
        if (session.state != CalibrationSessionState.COMPLETED) return false
        val records = (read() + CalibrationRecord(session.target, completedAt, session.summary)).takeLast(200)
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().put("target", record.target).put("completedAt", record.completedAt)
                .put("attempts", record.summary.attempts).put("successes", record.summary.successes))
        }
        return preferences.edit().putString("sessions", array.toString()).commit()
    }
}
