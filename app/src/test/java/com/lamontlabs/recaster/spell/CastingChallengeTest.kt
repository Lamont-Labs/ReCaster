package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class CastingChallengeTest{
 private fun game()=CastingChallenge(listOf("Lumos","Nox","Protego"),1000)
  @Test fun hit(){assertEquals(1,game().submit("lumos",1001).correct)}
  @Test fun firmwareUnderscoreNameMatchesCatalogSpell(){val c=CastingChallenge(listOf("Wingardium Leviosa"),0).submit("wingardium_leviosa",100);assertEquals(1,c.correct)}
 @Test fun miss(){val g=game().submit("Lumos",1001).submit(null,1002);assertEquals(0,g.streak);assertEquals(1,g.bestStreak)}
 @Test fun expiry(){assertEquals(game(),game().submit("Lumos",61000))}
 @Test fun completion(){val g=game().submit("Lumos",1001).submit("Nox",1002).submit("Protego",1003);assertTrue(g.finished(1003));assertEquals(3,g.bestStreak)}
 @Test fun seeded(){assertEquals(CastingChallenge.start(listOf("Lumos","Nox"),0,kotlin.random.Random(1)),CastingChallenge.start(listOf("Lumos","Nox"),0,kotlin.random.Random(1)))}
 @Test fun remaining(){assertEquals(0L,game().remaining(62000))}
}
