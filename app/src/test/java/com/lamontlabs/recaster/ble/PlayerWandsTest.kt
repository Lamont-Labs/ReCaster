package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class PlayerWandsTest{
 private fun device(address:String,kind:DeviceKind=DeviceKind.WAND)=DiscoveredDevice(address,"MCW-test",kind,-50)
 @Test fun duplicate(){val p=PlayerWands{_,_->};assertTrue(p.assign(WandPlayer.ONE,device("AA")));assertFalse(p.assign(WandPlayer.TWO,device("aa")))}
 @Test fun box(){assertFalse(PlayerWands{_,_->}.assign(WandPlayer.ONE,device("AA",DeviceKind.BOX)))}
 @Test fun route(){val events=mutableListOf<WandPlayer>();val p=PlayerWands{player,_->events.add(player)};p.assign(WandPlayer.ONE,device("AA"));p.assign(WandPlayer.TWO,device("BB"));p.route(WandPlayer.TWO,WandEvent.Spell("Lumos"));assertEquals(listOf(WandPlayer.TWO),events)}
 @Test fun removed(){val p=PlayerWands{_,_->fail("Unassigned event")};p.assign(WandPlayer.ONE,device("AA"));p.remove(WandPlayer.ONE);p.route(WandPlayer.ONE,WandEvent.KeepAlive);assertNull(p.address(WandPlayer.ONE))}
}
