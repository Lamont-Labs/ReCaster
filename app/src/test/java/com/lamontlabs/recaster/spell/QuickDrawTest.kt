package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class QuickDrawTest{
 private fun round()=QuickDraw("Lumos",3000,1500)
 @Test fun win(){val r=round().cast("lumos",3400).result!!;assertEquals(QuickDrawOutcome.WIN,r.outcome);assertEquals(400L,r.reactionMs!!)}
 @Test fun early(){assertNull(round().cast("Lumos",2999).result)}
 @Test fun wrong(){assertNull(round().cast("Nox",3100).result)}
 @Test fun firmwareUnderscoreNameMatchesCatalogSpell(){assertEquals(QuickDrawOutcome.WIN,QuickDraw("Wingardium Leviosa",3000,1500).cast("wingardium_leviosa",3100).result!!.outcome)}
 @Test fun retry(){assertEquals(QuickDrawOutcome.WIN,round().cast("Nox",3100).cast("Lumos",3200).result!!.outcome)}
 @Test fun deadline(){assertEquals(QuickDrawOutcome.LOSS,round().cast("Lumos",4500).result!!.outcome)}
 @Test fun timeout(){assertNull(round().tick(4499).result);assertEquals(QuickDrawOutcome.LOSS,round().tick(4500).result!!.outcome)}
 @Test fun terminal(){val r=round().cast("Lumos",3100);assertEquals(r,r.cast("Nox",3200).tick(9000))}
 @Test fun seeded(){val r=QuickDraw.start(listOf("Lumos"),1000,1500,kotlin.random.Random(3));assertTrue(r.readyAt in 3000..6000);assertEquals("Lumos",r.spell)}
}
