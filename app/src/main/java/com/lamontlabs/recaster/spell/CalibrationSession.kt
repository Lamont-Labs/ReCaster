package com.lamontlabs.recaster.spell

enum class CalibrationSessionState { ACTIVE, COMPLETED, CANCELLED }

class CalibrationSession private constructor(val target: String, val goal: Int) {
    var state = CalibrationSessionState.ACTIVE
        private set
    private var attempts = 0
    private var successes = 0
    val summary: PhysicalCalibrationSummary
        get() = PhysicalCalibrationSummary(attempts, successes)
    val remaining: Int get() = goal - attempts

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
        fun start(target: String, goal: Int = 10): CalibrationSession {
            require(goal in 1..100)
            return CalibrationSession(requireNotNull(SpellCatalog.find(target)).name, goal)
        }
    }
}
