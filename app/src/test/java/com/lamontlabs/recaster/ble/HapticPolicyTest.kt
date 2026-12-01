package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class HapticPolicyTest {
 @Test fun defaultOff(){assertEquals(HapticReadiness.DISABLED,HapticPolicy.readiness(false,DeviceKind.WAND,true))}
 @Test fun boxRejected(){assertEquals(HapticReadiness.WRONG_DEVICE,HapticPolicy.readiness(true,DeviceKind.BOX,true))}
 @Test fun unverified(){assertEquals(HapticReadiness.INITIALIZATION_UNVERIFIED,HapticPolicy.readiness(true,DeviceKind.WAND,false))}
 @Test fun pulse(){assertEquals(listOf(EffectStep.Buzz(100)),HapticPolicy.diagnosticPulse(100,HapticReadiness.READY))}
 @Test fun limits(){assertFalse(HapticPolicy.validate(listOf(EffectStep.Buzz(1001)),HapticReadiness.READY));assertFalse(HapticPolicy.validate(List(4){EffectStep.Buzz(1000)},HapticReadiness.READY))}
 @Test fun blocked(){assertFalse(HapticPolicy.validate(listOf(EffectStep.Buzz(100)),HapticReadiness.INITIALIZATION_UNVERIFIED))}
}
