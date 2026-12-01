package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class EffectPacketsTest {
 @Test fun prefixEveryFrame(){
  val steps=List(8){EffectStep.Light(it%4,255,0,0,100)}
  val frames=EffectEncoder.frames(steps,23)
  val packets=EffectEncoder.packets(steps,23)
  assertTrue(frames.size>1)
  assertEquals(frames.size*2,packets.size)
  frames.forEachIndexed{i,frame->assertArrayEquals(byteArrayOf(0x60),packets[i*2]);assertArrayEquals(frame,packets[i*2+1])}
 }
 @Test fun empty(){assertTrue(EffectEncoder.packets(emptyList()).isEmpty())}
}
