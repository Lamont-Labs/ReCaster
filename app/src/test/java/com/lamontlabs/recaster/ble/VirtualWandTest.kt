package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class VirtualWandTest {
 private val events=mutableListOf<WandEvent>()
 private val levels=mutableListOf<Int>()
 private val wand=VirtualWand({events.add(it)},{levels.add(it)},{})
 @Test fun session() { wand.connect(); wand.cast("Lumos"); wand.touch(15); wand.keepAlive(); wand.battery(42); wand.disconnect(); assertEquals(listOf(WandEvent.Spell("Lumos"),WandEvent.Touch(15),WandEvent.KeepAlive),events); assertEquals(listOf(100,42),levels); assertFalse(wand.connected) }
 @Test fun motionRoundTrip() { wand.connect(); val s=Sample(-32768,32767,0,1,-1,2048); wand.motion(listOf(s)); wand.motion(listOf(s)); assertEquals(listOf(WandEvent.Motion(0,listOf(s)),WandEvent.Motion(1,listOf(s))),events) }
 @Test(expected=IllegalStateException::class) fun disconnectedCast() { wand.cast("Lumos") }
 @Test(expected=IllegalArgumentException::class) fun invalidBattery() { wand.connect(); wand.battery(101) }
 @Test(expected=IllegalArgumentException::class) fun invalidTouch() { wand.connect(); wand.touch(16) }
}
