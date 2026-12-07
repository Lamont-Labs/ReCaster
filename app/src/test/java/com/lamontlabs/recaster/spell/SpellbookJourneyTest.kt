package com.lamontlabs.recaster.spell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellbookJourneyTest {
    private fun journey(vararg counts: Pair<String, Int>): SpellbookJourney {
        val byName = counts.toMap()
        return SpellbookJourney.from { name ->
            val count = byName[name] ?: 0
            PracticeStats(attempts = count, successes = count)
        }
    }

    @Test fun referenceManifestStartsWithEightSpells() {
        val fresh = journey()
        assertEquals(1, fresh.level)
        assertEquals(0, fresh.learningXp)
        assertEquals(50, fresh.xpToNextLevel)
        assertEquals(setOf("Colovaria", "Expelliarmus", "Finite", "Lumos", "Lumos Maxima", "Nox",
            "Petrificus Totalus", "Stupefy"), fresh.spells.filter { it.unlocked }.map { it.name }.toSet())
        assertEquals(listOf("Meteolojinx"), fresh.nextUnlocks.map { it.name })
    }

    @Test fun countersAwardTenXpUntilMasteryWithoutRewritingLifetimeCasts() {
        val learning = journey("Lumos" to 4)
        assertEquals(40, learning.learningXp)
        assertEquals(10, learning.xpToNextLevel)
        assertFalse(learning.status("Lumos")!!.mastered)
        val mastered = journey("Lumos" to 80)
        assertEquals(50, mastered.learningXp)
        assertEquals(2, mastered.level)
        assertEquals(80, mastered.status("lumos")!!.successfulCasts)
        assertEquals(5, mastered.status("lumos")!!.masteryCasts)
        assertTrue(mastered.status("Lumos")!!.mastered)
        assertTrue(mastered.status("Meteolojinx")!!.unlocked)
    }

    @Test fun oldResultsForLockedSpellsCannotUnlockThemselves() {
        val locked = journey("Expecto Patronum" to 20)
        assertFalse(locked.status("expecto_patronum")!!.unlocked)
        assertEquals(0, locked.learningXp)
        assertEquals(0, locked.status("Expecto Patronum")!!.masteryCasts)
        assertEquals(20, locked.status("Expecto Patronum")!!.successfulCasts)
        val nowEligible = journey("Expecto Patronum" to 20, "Lumos" to 5, "Nox" to 5)
        assertEquals(300, nowEligible.learningXp)
        assertEquals(20, nowEligible.status("Expecto Patronum")!!.goal)
        assertTrue(nowEligible.status("Expecto Patronum")!!.mastered)
    }

    @Test fun higherTiersAndMissesDoNotInflateProgress() {
        val intermediate = SpellbookJourney.from {
            if (it == "Colovaria") PracticeStats(attempts = 20, successes = 8) else PracticeStats()
        }
        assertEquals(80, intermediate.learningXp)
        assertEquals(10, intermediate.status("Colovaria")!!.goal)
        assertFalse(intermediate.status("Colovaria")!!.mastered)
        assertNull(intermediate.status("unknown"))
    }

    @Test fun fullProgressReachesDocumentedInitialLevelCap() {
        val complete = SpellbookJourney.from { PracticeStats(100, 100) }
        assertEquals(46, complete.level)
        assertEquals(2250, complete.learningXp)
        assertNull(complete.xpToNextLevel)
        assertEquals(SpellCatalog.entries.size, complete.unlockedCount)
        assertEquals(complete.unlockedCount, complete.masteryCount)
    }
    @Test fun spellbookSealOnlyAppearsForLockedOrMasteredSpells() {
        val fresh = journey()
        assertNull(fresh.status("Lumos")!!.seal)
        assertEquals(SpellSeal.LOCKED, fresh.status("Expecto Patronum")!!.seal)
        assertNull(journey("Lumos" to 4).status("Lumos")!!.seal)
        assertEquals(SpellSeal.MASTERED, journey("Lumos" to 5).status("Lumos")!!.seal)
    }

    @Test fun lockedHistoricalCastsDoNotPaintAnEarnedSeal() {
        val savedButLocked = journey("Expecto Patronum" to 20).status("Expecto Patronum")!!
        assertEquals(SpellSeal.LOCKED, savedButLocked.seal)
        val unlocked = journey("Expecto Patronum" to 20, "Lumos" to 5, "Nox" to 5)
        assertEquals(SpellSeal.MASTERED, unlocked.status("Expecto Patronum")!!.seal)
    }

}
