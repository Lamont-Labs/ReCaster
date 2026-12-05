package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.WandPlayer
import org.junit.Assert.*
import org.junit.Test

class DuelingClubMatchTest {
    @Test fun allThreeRoundsArePlayedBeforeAwardingTheTrophy() {
        val match = DuelingClubMatch()
            .recordRound(WandPlayer.ONE)
            .recordRound(WandPlayer.ONE)

        assertFalse(match.finished)
        assertNull(match.trophyWinner)
        assertEquals(2, match.roundsPlayed)

        val finalMatch = match.recordRound(WandPlayer.TWO)
        assertTrue(finalMatch.finished)
        assertEquals(WandPlayer.ONE, finalMatch.trophyWinner)
    }

    @Test fun matchEndsAfterThreeRounds() {
        val match = DuelingClubMatch()
            .recordRound(WandPlayer.ONE)
            .recordRound(WandPlayer.TWO)
            .recordRound(null)

        assertTrue(match.finished)
        assertNull(match.trophyWinner)
        assertEquals(3, match.roundsPlayed)
    }

    @Test fun completedMatchDoesNotAcceptMoreRounds() {
        val match = DuelingClubMatch()
            .recordRound(WandPlayer.ONE)
            .recordRound(WandPlayer.TWO)
            .recordRound(WandPlayer.TWO)

        assertEquals(match, match.recordRound(WandPlayer.ONE))
    }
}
