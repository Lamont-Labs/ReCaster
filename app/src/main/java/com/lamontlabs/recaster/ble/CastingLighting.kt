package com.lamontlabs.recaster.ble

object CastingLighting {
 fun failure():List<EffectStep> =
  listOf(EffectStep.Light(0,0,0,0,150))+(1..3).map{EffectStep.Light(it,45,0,0,150)}+
   EffectStep.Delay(180)+(0..3).map{EffectStep.Light(it,0,0,0,500)}
 fun success():List<EffectStep>{
  val sweep=(0..3).flatMap{listOf(EffectStep.Light(it,255,180,0,120),EffectStep.Delay(70))}
  return sweep+(0..3).map{EffectStep.Light(it,255,180,0,100)}+EffectStep.Delay(150)+
   (0..3).map{EffectStep.Light(it,255,255,255,150)}+EffectStep.Delay(200)+
   (0..3).map{EffectStep.Light(it,0,0,0,600)}
 }
 fun breathing(rgb:Int,phase:Int):List<EffectStep>{
  val intensity=if(phase==1)35 else 100
  val fade=if(phase==0)150 else 800
  return listOf(EffectStep.Light(0,0,0,0,fade))+(1..3).map{EffectStep.Light(it,((rgb shr 16) and 255)*intensity/100,((rgb shr 8) and 255)*intensity/100,(rgb and 255)*intensity/100,fade)}
 }
 fun colorPreview(rgb:Int):List<EffectStep> =
  listOf(EffectStep.Light(0,0,0,0,250))+(1..3).map{EffectStep.Light(it,(rgb shr 16) and 255,(rgb shr 8) and 255,rgb and 255,250)}+
   EffectStep.Delay(1200)+(0..3).map{EffectStep.Light(it,0,0,0,250)}
 fun phaseDelay(phase:Int)=if(phase==0)250L else 800L
 fun nextPhase(phase:Int)=if(phase==1)2 else 1
}
