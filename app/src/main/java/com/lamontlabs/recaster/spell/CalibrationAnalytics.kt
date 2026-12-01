package com.lamontlabs.recaster.spell

class CalibrationAnalytics(private val sessions: List<PhysicalCalibrationSummary>) {
    val total = PhysicalCalibrationSummary(sessions.sumOf { it.attempts }, sessions.sumOf { it.successes })
    val bestRate: Double? = sessions.mapNotNull { it.observedSuccessRate }.maxOrNull()
    val latestDelta: Double?
        get() {
            val latest = sessions.lastOrNull()?.observedSuccessRate ?: return null
            val previous = sessions.getOrNull(sessions.size - 2)?.observedSuccessRate ?: return null
            return latest - previous
        }
}
