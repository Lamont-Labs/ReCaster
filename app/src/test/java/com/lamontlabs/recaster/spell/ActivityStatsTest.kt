package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class ActivityStatsTest{
 @Test fun challenge(){val c=CastingChallenge(listOf("Lumos"),0).submit("Lumos",1);val s=ActivityStats().challenge(c).challenge(c);assertEquals(2,s.challenges);assertEquals(2,s.correct);assertEquals(1,s.bestScore);assertEquals(1,s.bestStreak)}
 @Test fun win(){val s=ActivityStats().duel(QuickDrawResult(QuickDrawOutcome.WIN,400));assertEquals(1,s.wins);assertEquals(400L,s.bestMs!!)}
 @Test fun loss(){val s=ActivityStats().duel(QuickDrawResult(QuickDrawOutcome.WRONG_SPELL,100));assertEquals(1,s.duels);assertEquals(0,s.wins);assertNull(s.bestMs)}
 @Test fun best(){val s=ActivityStats().duel(QuickDrawResult(QuickDrawOutcome.WIN,400)).duel(QuickDrawResult(QuickDrawOutcome.WIN,500)).duel(QuickDrawResult(QuickDrawOutcome.WIN,300));assertEquals(300L,s.bestMs!!)}
}
