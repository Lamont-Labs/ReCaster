package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class MasteryReviewTest {
    private fun withCounts(vararg counts: Pair<String, Int>): SpellbookJourney {
        val values = counts.toMap()
        return SpellbookJourney.from { PracticeStats(attempts=values[it] ?: 0, successes=values[it] ?: 0) }
    }
    @Test fun freshReviewHasOnlyUnlockedStarterSpells() {
        val j=withCounts()
        assertEquals(8,j.pendingMastery.size)
        assertEquals(j.spells.filter{it.unlocked}.toSet(),j.pendingMastery.toSet())
        assertTrue(j.pendingMastery.all{it.masteryCasts==0 && it.goal in setOf(5,10,20)})
    }
    @Test fun inProgressGoesFirstThenShortestRemaining() {
        val j=withCounts("Lumos" to 4,"Colovaria" to 6)
        assertEquals(listOf("Lumos","Colovaria"),j.pendingMastery.take(2).map{it.name})
        assertEquals(4,j.pendingMastery.first().masteryCasts)
        assertEquals(5,j.pendingMastery.first().goal)
    }
    @Test fun masteredSpellDisappearsAndNextUnlockedAppears() {
        val j=withCounts("Lumos" to 5)
        assertTrue(j.status("Lumos")!!.mastered)
        assertFalse(j.pendingMastery.any{it.name=="Lumos"})
        assertEquals(0,j.pendingMastery.first{it.name=="Meteolojinx"}.masteryCasts)
    }
    @Test fun lockedPriorFreePracticeDoesNotAppearOrAwardXp() {
        val j=withCounts("Expecto Patronum" to 9)
        assertEquals(0,j.learningXp)
        assertFalse(j.pendingMastery.any{it.name=="Expecto Patronum"})
    }
    @Test fun reviewDoesNotMutateOrInventProgressAtTheCap() {
        val j=SpellbookJourney.from{PracticeStats(attempts=100,successes=100)}
        assertNull(j.xpToNextLevel)
        assertEquals(46,j.level)
        assertEquals(emptyList<SpellJourneyStatus>(),j.pendingMastery)
        assertEquals(2250,j.learningXp)
    }
}
