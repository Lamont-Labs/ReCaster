package com.lamontlabs.recaster.ble
enum class MotionRecovery { WAIT, RESTART, DISCONNECT }
class MotionWatchdog(private val timeoutMs:Long=3000,private val maxRetries:Int=2){
 private var last:Long?=null
 private var retries=0
 fun start(now:Long){last=now;retries=0}
 fun packet(now:Long){if(last!=null){last=now;retries=0}}
 fun stop(){last=null;retries=0}
 fun check(now:Long):MotionRecovery{
  val previous=last?:return MotionRecovery.WAIT
  if(now-previous<timeoutMs)return MotionRecovery.WAIT
  if(retries>=maxRetries){stop();return MotionRecovery.DISCONNECT}
  retries++;last=now;return MotionRecovery.RESTART
 }
}
