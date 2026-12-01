package com.lamontlabs.recaster.ble

sealed interface EffectStep {
 data class Light(val group:Int,val red:Int,val green:Int,val blue:Int,val milliseconds:Int):EffectStep
 data class Delay(val milliseconds:Int):EffectStep
 data class Buzz(val milliseconds:Int):EffectStep
}
data class TimedEffectFrame(val bytes:ByteArray,val waitMs:Long)
object EffectEncoder {
 private fun duration(n:Int,max:Int=65535):ByteArray {
  require(n in 0..max)
  return byteArrayOf(n.toByte(),(n shr 8).toByte())
 }
 private fun encode(s:EffectStep):ByteArray = when(s) {
  is EffectStep.Light -> {
   require(s.group in 0..3 && listOf(s.red,s.green,s.blue).all{it in 0..255})
   byteArrayOf(0x22,s.group.toByte(),s.red.toByte(),s.green.toByte(),s.blue.toByte())+duration(s.milliseconds)
  }
  is EffectStep.Delay -> byteArrayOf(0x10)+duration(s.milliseconds)
  is EffectStep.Buzz -> byteArrayOf(0x50)+duration(s.milliseconds,32767)
 }
 fun timedFrames(steps:List<EffectStep>,mtu:Int=23):List<TimedEffectFrame> {
  require(mtu in 23..517 && steps.size<=256)
  val limit=mtu-3
  val result=mutableListOf<TimedEffectFrame>()
  var frame=byteArrayOf(0x68)
  var wait=0L
  for(step in steps) {
   val bytes=encode(step)
   if(frame.size+bytes.size>limit) { result.add(TimedEffectFrame(frame,wait)); frame=byteArrayOf(0x68);wait=0 }
   frame+=bytes
   if(step is EffectStep.Delay)wait+=step.milliseconds
  }
  if(frame.size>1) result.add(TimedEffectFrame(frame,wait))
  return result
 }
 fun frames(steps:List<EffectStep>,mtu:Int=23):List<ByteArray> = timedFrames(steps,mtu).map{it.bytes}
 fun packets(steps:List<EffectStep>,mtu:Int=23):List<ByteArray> = frames(steps,mtu).flatMap{listOf(prefix(),it)}
 fun prefix()=byteArrayOf(0x60)
 fun clear()=byteArrayOf(0x40)
}
