package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class BoxEffectsTest {
 @Test fun groupZero(){assertTrue(BoxEffects.supports(listOf(EffectStep.Light(0,1,2,3,100))))}
 @Test fun rejectsOtherGroups(){assertFalse(BoxEffects.supports(listOf(EffectStep.Light(1,1,2,3,100))))}
 @Test fun rejectsBuzz(){assertFalse(BoxEffects.supports(listOf(EffectStep.Buzz(100))))}
 @Test fun mapping(){val light=EffectStep.Light(0,1,2,3,100);assertEquals(listOf(light,EffectStep.Delay(50)),BoxEffects.fromWand(listOf(light,EffectStep.Light(3,1,2,3,100),EffectStep.Delay(50))))}
 @Test fun noLight(){assertTrue(BoxEffects.fromWand(listOf(EffectStep.Delay(50))).isEmpty())}
}
