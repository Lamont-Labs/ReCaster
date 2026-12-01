package com.lamontlabs.recaster.ble

enum class HapticReadiness { DISABLED, WRONG_DEVICE, INITIALIZATION_UNVERIFIED, READY }
object HapticPolicy {
 const val MAX_PULSE_MS=1000
 const val MAX_TOTAL_MS=3000
 fun readiness(enabled:Boolean,kind:DeviceKind,verifiedInitialization:Boolean):HapticReadiness = when {
  !enabled -> HapticReadiness.DISABLED
  kind!=DeviceKind.WAND -> HapticReadiness.WRONG_DEVICE
  !verifiedInitialization -> HapticReadiness.INITIALIZATION_UNVERIFIED
  else -> HapticReadiness.READY
 }
 fun validate(steps:List<EffectStep>,state:HapticReadiness):Boolean {
  val pulses=steps.filterIsInstance<EffectStep.Buzz>()
  return pulses.isEmpty() || (state==HapticReadiness.READY && pulses.all{it.milliseconds in 1..MAX_PULSE_MS} && pulses.sumOf{it.milliseconds.toLong()}<=MAX_TOTAL_MS)
 }
 fun diagnosticPulse(milliseconds:Int,state:HapticReadiness):List<EffectStep> {
  val steps=listOf(EffectStep.Buzz(milliseconds))
  require(validate(steps,state))
  return steps
 }
}
