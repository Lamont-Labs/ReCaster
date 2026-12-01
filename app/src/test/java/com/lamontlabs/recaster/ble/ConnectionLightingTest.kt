package com.lamontlabs.recaster.ble

import org.junit.Assert.*
import org.junit.Test

class ConnectionLightingTest {
 @Test fun handleToTipThenWhiteFlash(){
  val lights=ConnectionLighting.steps().filterIsInstance<EffectStep.Light>()
  assertEquals(listOf(3,2,1,0),lights.take(4).map{it.group})
  assertEquals(EffectStep.Light(0,255,255,255,80),lights[4])
  assertEquals(EffectStep.Light(0,0,48,96,200),lights[5])
 }
 @Test fun finalFadeCoversEveryGroup(){
  val lights=ConnectionLighting.steps().filterIsInstance<EffectStep.Light>()
  assertEquals((0..3).map{EffectStep.Light(it,0,48,96,300)},lights.drop(6).take(4))
  assertEquals((0..3).map{EffectStep.Light(it,0,0,0,1200)},lights.takeLast(4))
 }
 @Test fun noMotorCommandsAndSafePacketSizes(){
  val steps=ConnectionLighting.steps()
  assertFalse(steps.any{it is EffectStep.Buzz})
  for(mtu in listOf(23,64,247,517)){
   val frames=EffectEncoder.timedFrames(steps,mtu)
   assertTrue(frames.isNotEmpty())
   assertTrue(frames.all{it.bytes.size<=mtu-3&&it.bytes.first()==0x68.toByte()})
   assertEquals(1710L,frames.sumOf{it.waitMs})
  }
 }
 @Test fun customColorsPreserveSequence(){
  for(rgb in listOf(0x600000,0x006000,0x604800,0x480060,0x606060,0x123456)){
   val r=(rgb shr 16) and 255
   val g=(rgb shr 8) and 255
   val b=rgb and 255
   val lights=ConnectionLighting.steps(rgb).filterIsInstance<EffectStep.Light>()
   assertEquals((3 downTo 0).map{EffectStep.Light(it,r,g,b,140)},lights.take(4))
   assertEquals(EffectStep.Light(0,255,255,255,80),lights[4])
   assertEquals(EffectStep.Light(0,r,g,b,200),lights[5])
   assertEquals((0..3).map{EffectStep.Light(it,r,g,b,300)},lights.drop(6).take(4))
   assertEquals((0..3).map{EffectStep.Light(it,0,0,0,1200)},lights.takeLast(4))
  }
 }
 @Test fun customColorsPreserveTimingAndPacketLimits(){
  for(rgb in listOf(0x600000,0x006000,0x123456)){
   val steps=ConnectionLighting.steps(rgb)
   assertFalse(steps.any{it is EffectStep.Buzz})
   assertEquals(ConnectionLighting.steps().filterIsInstance<EffectStep.Delay>(),steps.filterIsInstance<EffectStep.Delay>())
   for(mtu in listOf(23,64,247,517)){
    val frames=EffectEncoder.timedFrames(steps,mtu)
    assertTrue(frames.isNotEmpty())
    assertTrue(frames.all{it.bytes.size<=mtu-3&&it.bytes.first()==0x68.toByte()})
    assertEquals(1710L,frames.sumOf{it.waitMs})
   }
  }
 }
 @Test fun separateColorsDoNotMutateDefault(){
  val blue=ConnectionLighting.steps()
  val red=ConnectionLighting.steps(0x600000)
  val green=ConnectionLighting.steps(0x006000)
  assertNotEquals(red,green)
  assertEquals(blue,ConnectionLighting.steps())
  assertEquals(EffectStep.Light(3,96,0,0,140),red.first())
  assertEquals(EffectStep.Light(3,0,96,0,140),green.first())
 }
}
