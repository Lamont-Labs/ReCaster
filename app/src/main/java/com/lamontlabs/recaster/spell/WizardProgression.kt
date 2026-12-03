package com.lamontlabs.recaster.spell

data class WizardProgression(
    val practicePoints: Int,
    val level: Int,
    val pointsInLevel: Int,
    val practiceBadges: Int,
    val spellCount: Int,
    val estimatedUnlockedSpellCount: Int
) {
    companion object {
        const val POINTS_PER_ESTIMATED_LEVEL = 50

        fun from(spells: List<PracticeStats>): WizardProgression {
            val badges = spells.count { it.mastered }
            val points = spells.sumOf { it.successes }
            val level = 1 + points / POINTS_PER_ESTIMATED_LEVEL
            return WizardProgression(
                practicePoints = points,
                level = level,
                pointsInLevel = points % POINTS_PER_ESTIMATED_LEVEL,
                practiceBadges = badges,
                spellCount = spells.size,
                estimatedUnlockedSpellCount = if (spells.isEmpty()) 0 else minOf(spells.size, 5 + (level - 1) * 5)
            )
        }
    }
}
