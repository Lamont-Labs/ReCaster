package com.lamontlabs.recaster.ble

/** Lighting-only welcome sequence; motor commands remain disabled. */
object ConnectionLighting {
 fun steps():List<EffectStep> = buildList {
  for(group in 3 downTo 0){
   add(EffectStep.Light(group,0,48,96,140))
   add(EffectStep.Delay(110))
  }
  add(EffectStep.Light(0,255,255,255,80))
  add(EffectStep.Delay(120))
  add(EffectStep.Light(0,0,48,96,200))
  add(EffectStep.Delay(250))
  for(group in 0..3)add(EffectStep.Light(group,0,48,96,300))
  add(EffectStep.Delay(900))
  for(group in 0..3)add(EffectStep.Light(group,0,0,0,1200))
 }
}
