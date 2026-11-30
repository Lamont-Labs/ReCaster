package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class EffectEncoderTest {
 @Test fun lightBytes() { assertArrayEquals(byteArrayOf(0x68,0x22,0,-1,0,0,0x20,3),EffectEncoder.frames(listOf(EffectStep.Light(0,255,0,0,800))).single()) }
 @Test fun timingBytes() { assertArrayEquals(byteArrayOf(0x68,0x10,0,1,0x50,-1,127),EffectEncoder.frames(listOf(EffectStep.Delay(256),EffectStep.Buzz(32767))).single()) }
 @Test fun splitAtBoundary() { val frames=EffectEncoder.frames(List(4){EffectStep.Light(it,255,0,0,800)}); assertEquals(2,frames.size); assertEquals(listOf(15,15),frames.map{it.size}); assertTrue(frames.all{it[0]==0x68.toByte()}) }
 @Test fun empty() { assertTrue(EffectEncoder.frames(emptyList()).isEmpty()) }
 @Test fun controlBytes() { assertArrayEquals(byteArrayOf(0x60),EffectEncoder.prefix()); assertArrayEquals(byteArrayOf(0x40),EffectEncoder.clear()) }
 @Test(expected=IllegalArgumentException::class) fun invalidGroup() { EffectEncoder.frames(listOf(EffectStep.Light(4,0,0,0,1))) }
 @Test(expected=IllegalArgumentException::class) fun invalidColor() { EffectEncoder.frames(listOf(EffectStep.Light(0,256,0,0,1))) }
 @Test(expected=IllegalArgumentException::class) fun invalidBuzz() { EffectEncoder.frames(listOf(EffectStep.Buzz(32768))) }
 @Test(expected=IllegalArgumentException::class) fun invalidDuration() { EffectEncoder.frames(listOf(EffectStep.Delay(-1))) }
}
