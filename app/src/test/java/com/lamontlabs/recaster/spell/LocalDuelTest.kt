package com.lamontlabs.recaster.spell
import com.lamontlabs.recaster.ble.WandPlayer
import org.junit.Assert.*
import org.junit.Test
class LocalDuelTest{
 private fun round()=LocalDuel("Lumos",3000,11000)
 @Test fun winner(){assertEquals(WandPlayer.TWO,round().cast(WandPlayer.TWO,"Lumos",3500).winner)}
 @Test fun firmwareUnderscoreNameMatchesCatalogSpell(){assertEquals(WandPlayer.TWO,LocalDuel("Wingardium Leviosa",3000,11000).cast(WandPlayer.TWO,"wingardium_leviosa",3100).winner)}
 @Test fun terminal(){val r=round().cast(WandPlayer.ONE,"Lumos",3500);assertEquals(r,r.cast(WandPlayer.TWO,"Lumos",3501))}
 @Test fun early(){val r=round().cast(WandPlayer.ONE,"Lumos",2999);assertTrue(r.eliminated.isEmpty());assertFalse(r.finished)}
 @Test fun wrong(){val r=round().cast(WandPlayer.ONE,"Nox",3500);assertEquals(WandPlayer.TWO,r.cast(WandPlayer.TWO,"Lumos",3600).winner)}
 @Test fun both(){assertFalse(round().cast(WandPlayer.ONE,null,3500).cast(WandPlayer.TWO,null,3600).finished)}
 @Test fun retry(){assertEquals(WandPlayer.ONE,round().cast(WandPlayer.ONE,"Nox",3500).cast(WandPlayer.ONE,"Lumos",3600).winner)}
 @Test fun timeout(){assertTrue(round().tick(11000).finished);assertNull(round().cast(WandPlayer.ONE,"Lumos",11000).winner)}
}
