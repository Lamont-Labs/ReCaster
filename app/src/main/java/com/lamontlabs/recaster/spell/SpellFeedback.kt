package com.lamontlabs.recaster.spell
import kotlin.math.*

data class FeedbackCue(val color:Long,val startHz:Double,val endHz:Double,val durationMs:Int)
object SpellFeedback {
 fun cue(name:String):FeedbackCue=when(SpellCatalog.find(name)?.name){
  "Lumos"->FeedbackCue(0xFFFFE4A0,440.0,880.0,500)
  "Nox"->FeedbackCue(0xFF777799,660.0,180.0,400)
  "Protego"->FeedbackCue(0xFF559DFF,320.0,640.0,600)
  "Incendio"->FeedbackCue(0xFFFF713B,180.0,90.0,550)
  "Wingardium Leviosa"->FeedbackCue(0xFFB88BFF,330.0,990.0,700)
  else->FeedbackCue(0xFF999999,220.0,160.0,200)
 }
 fun pcm(cue:FeedbackCue,sampleRate:Int=22050):ShortArray {
  require(sampleRate in 8000..48000 && cue.durationMs in 1..2000)
  require(cue.startHz.isFinite() && cue.endHz.isFinite() && cue.startHz in 20.0..(sampleRate/2.0-1) && cue.endHz in 20.0..(sampleRate/2.0-1))
  val n=sampleRate*cue.durationMs/1000
  var phase=0.0
  return ShortArray(n){i->
   val t=i.toDouble()/(n-1).coerceAtLeast(1)
   val hz=cue.startHz+(cue.endHz-cue.startHz)*t
   phase+=2*PI*hz/sampleRate
   val envelope=min(1.0,min(t*20,(1-t)*8))
   (sin(phase)*envelope*7000).toInt().toShort()
  }
 }
}
