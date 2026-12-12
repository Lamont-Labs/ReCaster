package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class WizardProgressionTest {
    @Test fun noBadgesStartsAtEstimatedLevelOne() {
        val progress = WizardProgression.from(listOf(PracticeStats(), PracticeStats()))

        assertEquals(0, progress.practicePoints)
        assertEquals(1, progress.level)
        assertEquals(0, progress.pointsInLevel)
        assertEquals(2, progress.estimatedUnlockedSpellCount)
    }

    @Test fun fiftySuccessfulCastsAdvanceEstimatedLevelAndUnlockFiveMoreSpells() {
        val spells = List(61) { index ->
            if (index < 5) PracticeStats(attempts = 10, successes = 10) else PracticeStats()
        }
        val progress = WizardProgression.from(spells)

        assertEquals(5, progress.practiceBadges)
        assertEquals(50, progress.practicePoints)
        assertEquals(2, progress.level)
        assertEquals(0, progress.pointsInLevel)
        assertEquals(10, progress.estimatedUnlockedSpellCount)
    }

    @Test fun incompletePhysicalPracticeDoesNotEarnBadges() {
        val progress = WizardProgression.from(listOf(
            PracticeStats(attempts = 9, successes = 9),
            PracticeStats(attempts = 20, successes = 10)
        ))

        assertEquals(1, progress.practiceBadges)
        assertEquals(2, progress.spellCount)
        assertEquals(19, progress.practicePoints)
        assertEquals(1, progress.level)
    }
}
