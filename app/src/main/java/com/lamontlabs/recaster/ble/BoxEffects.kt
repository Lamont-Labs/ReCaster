package com.lamontlabs.recaster.ble
object BoxEffects {
 fun supports(steps:List<EffectStep>):Boolean = steps.isNotEmpty() && steps.all {
  when(it){is EffectStep.Light->it.group==0;is EffectStep.Delay->true;is EffectStep.Buzz->false}
 }
 fun fromWand(steps:List<EffectStep>):List<EffectStep> = steps.filter {
  when(it){is EffectStep.Light->it.group==0;is EffectStep.Delay->true;is EffectStep.Buzz->false}
 }.takeIf{list->list.any{it is EffectStep.Light}}.orEmpty()
}
