package com.lamontlabs.recaster.spell

import android.content.SharedPreferences
import org.json.JSONObject

class CalibrationCheckpoint(private val preferences: SharedPreferences, private val history: CalibrationHistory) {
    private var volatileRecord: CalibrationRecord? = null
    val hasPending: Boolean get() = volatileRecord != null || preferences.contains("pending")

    fun submit(session: CalibrationSession, time: Long): Boolean {
        if (hasPending || session.state != CalibrationSessionState.COMPLETED || time < 0) return false
        volatileRecord = CalibrationRecord(session.target, time, session.summary, session.id)
        return retry()
    }

    fun retry(): Boolean = runCatching {
        val record = volatileRecord ?: decode(preferences.getString("pending", null) ?: return false)
        val encoded = JSONObject().put("version", 1).put("id", record.id)
            .put("target", record.target).put("time", record.completedAt)
            .put("attempts", record.summary.attempts).put("successes", record.summary.successes).toString()
        if (!preferences.edit().putString("pending", encoded).commit()) return false
        if (!history.appendRecord(record)) return false
        if (!preferences.edit().remove("pending").commit()) return false
        volatileRecord = null
        true
    }.getOrDefault(false)

    private fun decode(raw: String): CalibrationRecord {
        val item = JSONObject(raw)
        require(item.getInt("version") == 1)
        return CalibrationRecord(item.getString("target"), item.getLong("time"),
            PhysicalCalibrationSummary(item.getInt("attempts"), item.getInt("successes")), item.getString("id"))
    }
}
