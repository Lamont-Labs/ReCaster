package com.lamontlabs.recaster.spell

enum class CalibrationSessionState { ACTIVE, COMPLETED, CANCELLED }

class CalibrationSession private constructor(val target: String, val goal: Int, val id: String = java.util.UUID.randomUUID().toString()) {
    var state = CalibrationSessionState.ACTIVE
        private set
    private var attempts = 0
    private var successes = 0
    val summary: PhysicalCalibrationSummary
        get() = PhysicalCalibrationSummary(attempts, successes)
    val remaining: Int get() = goal - attempts
    val recommendation: String
        get() = when {
            state == CalibrationSessionState.CANCELLED -> "Session cancelled; partial results only."
            state == CalibrationSessionState.ACTIVE -> "Complete the remaining scored attempts."
            successes == 0 -> "Review the reference and captured traces before repeating calibration."
            successes < attempts -> "Review missed casts and repeat calibration with consistent technique."
            else -> "Repeat at varied casting speeds to assess consistency."
        }

    /** Call only for a scored physical attempt associated with this session's target. */
    fun record(result: PhysicalPracticeResult): Boolean {
        if (state != CalibrationSessionState.ACTIVE || result.target != target) return false
        attempts++
        if (result.success) successes++
        if (attempts == goal) state = CalibrationSessionState.COMPLETED
        return true
    }

    fun cancel() {
        if (state == CalibrationSessionState.ACTIVE) state = CalibrationSessionState.CANCELLED
    }

    companion object {
        fun restoreActive(target: String, goal: Int, id: String, summary: PhysicalCalibrationSummary): CalibrationSession {
            require(goal in 1..100 && summary.attempts < goal && id.isNotBlank())
            return CalibrationSession(requireNotNull(SpellCatalog.find(target)).name, goal, id).also {
                it.attempts = summary.attempts
                it.successes = summary.successes
            }
        }

        fun start(target: String, goal: Int = 10): CalibrationSession {
            require(goal in 1..100)
            return CalibrationSession(requireNotNull(SpellCatalog.find(target)).name, goal)
        }
    }
}
