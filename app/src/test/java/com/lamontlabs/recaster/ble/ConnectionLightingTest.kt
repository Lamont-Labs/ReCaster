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
}
