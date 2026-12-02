package com.lamontlabs.recaster.ble

import org.junit.Test
import org.junit.Assert.*

class CastingLightingTest {
 @Test fun failureKeepsTipDark(){
  val s=CastingLighting.failure()
  assertEquals(listOf(EffectStep.Light(0,0,0,0,150))+(1..3).map{EffectStep.Light(it,45,0,0,150)}+EffectStep.Delay(180)+(0..3).map{EffectStep.Light(it,0,0,0,500)},s)
 }
 @Test fun successSweepAndFade(){
  val s=CastingLighting.success()
  assertEquals((0..3).flatMap{listOf(EffectStep.Light(it,255,180,0,120),EffectStep.Delay(70))},s.take(8))
  assertEquals((0..3).map{EffectStep.Light(it,255,180,0,100)},s.subList(8,12))
  assertEquals(EffectStep.Delay(150),s[12])
  assertEquals((0..3).map{EffectStep.Light(it,255,255,255,150)},s.subList(13,17))
  assertEquals(EffectStep.Delay(200),s[17])
  assertEquals((0..3).map{EffectStep.Light(it,0,0,0,600)},s.takeLast(4))
 }
 @Test fun breathingColorAndTiming(){
  for(p in 0..2){
   val fade=if(p==0)150 else 800
   val rgb=if(p==1)35 else 100
   assertEquals(listOf(EffectStep.Light(0,0,0,0,fade))+(1..3).map{EffectStep.Light(it,rgb,rgb/2,0,fade)},CastingLighting.breathing(0x643200,p))
  }
  assertEquals(250L,CastingLighting.phaseDelay(0))
  assertEquals(1600L,CastingLighting.phaseDelay(1)+CastingLighting.phaseDelay(2))
  assertEquals(listOf(1,2,1),(0..2).map{CastingLighting.nextPhase(it)})
 }
 @Test fun colorPreviewPreservesRgbAndKeepsTipDark(){
  for(rgb in listOf(0x003060,0x600000,0x006000,0x604800,0x480060,0x606060,0x123456)){
   val expected=listOf(EffectStep.Light(0,0,0,0,250))+
    (1..3).map{EffectStep.Light(it,(rgb shr 16) and 255,(rgb shr 8) and 255,rgb and 255,250)}+
    EffectStep.Delay(1200)+(0..3).map{EffectStep.Light(it,0,0,0,250)}
   assertEquals(expected,CastingLighting.colorPreview(rgb))
  }
 }
 @Test fun colorPreviewDoesNotLeakPreviousColor(){
  val first=CastingLighting.colorPreview(0x600000)
  val second=CastingLighting.colorPreview(0x006000)
  assertEquals(EffectStep.Light(1,96,0,0,250),first[1])
  assertEquals(EffectStep.Light(1,0,96,0,250),second[1])
  assertEquals(first,CastingLighting.colorPreview(0x600000))
 }
 @Test fun allAnimationsRespectPacketLimitsAndExcludeBuzz(){
  val sequences=listOf(CastingLighting.failure(),CastingLighting.success(),CastingLighting.colorPreview(0x123456))+(0..2).map{CastingLighting.breathing(0xffffff,it)}
  for(s in sequences){
   assertFalse(s.any{it is EffectStep.Buzz})
   for(mtu in listOf(23,64,247,517)){
    val frames=EffectEncoder.timedFrames(s,mtu)
    assertTrue(frames.all{it.bytes.size<=mtu-3})
    assertEquals(s.filterIsInstance<EffectStep.Delay>().sumOf{it.milliseconds.toLong()},frames.sumOf{it.waitMs})
   }
  }
 }
}
