package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.*
import org.junit.Assert.*
import org.junit.Test

class CompetitiveScoringIntegrationTest {
    private var castingTime=0L
    private fun session(score: (String?) -> Unit) =
        CastingSession(DirectionalMatcher(GestureLibrary.load(emptyMap()))) { score(it.name) }
            .also { it.clock={castingTime}; it.onUnrecognized = { score(null) } }

    private fun cast(session: CastingSession, name: String) {
        repeat(2) { session.accept(WandEvent.Touch(15)) }
        repeat(3) { session.accept(WandEvent.Spell(name)) }
        castingTime+=500
        repeat(3) { session.accept(WandEvent.Touch(0)); session.flush() }
    }

    @Test fun quickDrawIgnoresEarlyWrongAndPostRoundCasts() {
        var now = 900L
        var round = QuickDraw("Lumos", 1000, 2000)
        val wand = session { round = round.cast(it, now) }
        cast(wand, "Lumos")
        assertNull(round.result)
        now = 1100
        cast(wand, "Nox")
        assertNull(round.result)
        cast(wand, "Lumos")
        assertEquals(QuickDrawOutcome.WIN, round.result?.outcome)
        assertEquals(100L, round.result?.reactionMs)
        val finished = round
        now = 4000
        cast(wand, "Nox")
        assertEquals(finished, round)
    }

    @Test fun independentWandsCannotOverwriteWinner() {
        var round = LocalDuel("Lumos", 1000, 31000)
        val first = session { round = round.cast(WandPlayer.ONE, it, 1200) }
        val second = session { round = round.cast(WandPlayer.TWO, it, 1300) }
        cast(first, "Nox")
        assertFalse(round.finished)
        cast(second, "Lumos")
        assertEquals(WandPlayer.TWO, round.winner)
        cast(first, "Lumos")
        assertEquals(WandPlayer.TWO, round.winner)
        assertTrue(round.finished)
    }

    @Test fun challengeConsumesOneTargetPerTouchCycle() {
        var challenge = CastingChallenge(listOf("Lumos", "Lumos", "Nox"), 1000)
        val wand = session { challenge = challenge.submit(it, 1200) }
        cast(wand, "Lumos")
        assertEquals(1, challenge.index)
        cast(wand, "Lumos")
        assertEquals(2, challenge.correct)
        cast(wand, "Lumos")
        assertEquals(3, challenge.index)
        assertEquals(2, challenge.correct)
        assertEquals(2, challenge.bestStreak)
        assertEquals(0, challenge.streak)
        val finished = challenge
        cast(wand, "Nox")
        assertEquals(finished, challenge)
    }

    @Test fun invalidMotionDoesNotAdvanceChallenge() {
        var challenge = CastingChallenge(listOf("Lumos"), 1000)
        val wand = session { challenge = challenge.submit(it, 1200) }
        repeat(5) { wand.accept(WandEvent.Motion(it, List(19) { Sample(0,0,0,0,0,2048) })) }
        wand.accept(WandEvent.Touch(15))
        repeat(6) { wand.accept(WandEvent.Motion(it+6, List(19) { Sample(0,0,1600,0,0,2048) })) }
        castingTime+=500
        wand.accept(WandEvent.Touch(0))
        wand.flush()
        assertEquals(0, challenge.index)
    }
}
