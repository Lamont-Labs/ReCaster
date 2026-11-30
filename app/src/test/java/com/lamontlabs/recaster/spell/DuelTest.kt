package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class DuelTest {
 @Test fun attack(){assertEquals(DuelState(86,75,1),Duel(DuelDifficulty.NORMAL).cast("Incendio"))}
 @Test fun defense(){assertEquals(DuelState(100,100,1),Duel(DuelDifficulty.HARD).cast("Protego"))}
 @Test fun miss(){assertEquals(78,Duel(DuelDifficulty.HARD).cast(null).health)}
 @Test fun victory(){val d=Duel(DuelDifficulty.EASY);repeat(4){d.cast("Incendio")};assertEquals(DuelOutcome.VICTORY,d.state.outcome);assertEquals(d.state,d.cast(null))}
 @Test fun defeat(){val d=Duel(DuelDifficulty.HARD);repeat(5){d.cast(null)};assertEquals(DuelOutcome.DEFEAT,d.state.outcome);assertEquals(0,d.state.health)}
 @Test fun reset(){val d=Duel(DuelDifficulty.NORMAL);d.cast(null);d.reset();assertEquals(DuelState(),d.state)}
}
