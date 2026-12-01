package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class TimedEffectTest {
 @Test fun splitDelay(){
  val steps=listOf(EffectStep.Light(0,1,2,3,100),EffectStep.Delay(250),EffectStep.Light(1,1,2,3,100),EffectStep.Delay(500))
  val frames=EffectEncoder.timedFrames(steps,23)
  assertEquals(listOf(250L,500L),frames.map{it.waitMs})
  assertEquals(2,frames.size)
 }
 @Test fun parallelFades(){assertEquals(0L,EffectEncoder.timedFrames(listOf(EffectStep.Light(0,1,2,3,900))).single().waitMs)}
 @Test fun sumDelays(){assertEquals(300L,EffectEncoder.timedFrames(listOf(EffectStep.Delay(100),EffectStep.Delay(200))).single().waitMs)}
}
