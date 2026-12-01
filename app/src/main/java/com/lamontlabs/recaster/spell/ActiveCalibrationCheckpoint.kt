package com.lamontlabs.recaster.spell

import android.content.SharedPreferences
import org.json.JSONObject

class ActiveCalibrationCheckpoint(private val preferences: SharedPreferences) {
    val exists: Boolean get() = preferences.contains("active")
    fun save(session: CalibrationSession): Boolean {
        if (session.state != CalibrationSessionState.ACTIVE) return false
        val summary = session.summary
        return preferences.edit().putString("active", JSONObject().put("version", 1)
            .put("target", session.target).put("goal", session.goal).put("id", session.id)
            .put("attempts", summary.attempts).put("successes", summary.successes).toString()).commit()
    }
    fun restore(): CalibrationSession? = runCatching {
        val item = JSONObject(preferences.getString("active", null) ?: return null)
        require(item.getInt("version") == 1)
        CalibrationSession.restoreActive(item.getString("target"), item.getInt("goal"), item.getString("id"),
            PhysicalCalibrationSummary(item.getInt("attempts"), item.getInt("successes")))
    }.getOrNull()
    fun clear(): Boolean = preferences.edit().remove("active").commit()
}
