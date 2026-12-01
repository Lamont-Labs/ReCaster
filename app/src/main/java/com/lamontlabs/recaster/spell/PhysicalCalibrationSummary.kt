package com.lamontlabs.recaster.spell

/** Descriptive practice evidence, not a statistical estimate of recognition accuracy. */
data class PhysicalCalibrationSummary(val attempts: Int, val successes: Int) {
    init { require(attempts >= 0 && successes in 0..attempts) }
    val misses: Int get() = attempts - successes
    val observedSuccessRate: Double? get() =
        if (attempts == 0) null else successes.toDouble() / attempts
    fun hasMinimumSamples(minimum: Int = 10): Boolean {
        require(minimum > 0)
        return attempts >= minimum
    }
    companion object {
        fun read(training: Training, spell: String): PhysicalCalibrationSummary {
            val stats = training.stats(spell, PracticeSource.PHYSICAL)
            return PhysicalCalibrationSummary(stats.attempts, stats.successes)
        }
    }
}
