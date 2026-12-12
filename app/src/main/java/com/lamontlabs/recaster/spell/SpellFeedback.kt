package com.lamontlabs.recaster.spell
import kotlin.math.*

data class FeedbackCue(val color:Long,val startHz:Double,val endHz:Double,val durationMs:Int)
object SpellFeedback {
 fun cue(name:String):FeedbackCue {
  when(SpellCatalog.find(name)?.name){
   "Lumos"->return FeedbackCue(0xFFFFE4A0,440.0,880.0,500)
   "Nox"->return FeedbackCue(0xFF777799,660.0,180.0,400)
   "Protego"->return FeedbackCue(0xFF559DFF,320.0,640.0,600)
   "Incendio"->return FeedbackCue(0xFFFF713B,180.0,90.0,550)
   "Wingardium Leviosa"->return FeedbackCue(0xFFB88BFF,330.0,990.0,700)
  }
  val normalized=SpellNames.key(name)
  val seed=normalized.hashCode().toLong() and 0x7fffffffL
  val color=0xFF000000L or (seed and 0x00FFFFFFL)
  val start=220.0+(seed%1200)
  val end=180.0+((seed*31L)%1400)
  val duration=280+((seed*97L)%650).toInt()
  return FeedbackCue(color,start,end,duration)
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
   val envelope=sin(PI*t).coerceAtLeast(0.0).pow(0.72)
   val shimmer=0.96+0.04*sin(2*PI*5.0*t)
   val tone=sin(phase)+0.22*sin(phase*2.01)+0.08*sin(phase*3.03)
   (tone*envelope*shimmer*4800).coerceIn(-7000.0,7000.0).toInt().toShort()
  }
 }
}
