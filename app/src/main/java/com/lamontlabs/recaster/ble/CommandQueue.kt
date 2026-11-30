package com.lamontlabs.recaster.ble

internal class CommandQueue(private val capacity:Int=128) {
 private val pending=ArrayDeque<ByteArray>()
 var active=false
  private set
 fun offer(frames:List<ByteArray>):Boolean {
  if(frames.size>capacity-pending.size-(if(active) 1 else 0) || frames.any{it.isEmpty() || it.size>514}) return false
  frames.forEach{pending.addLast(it.copyOf())}
  return true
 }
 fun next():ByteArray? {
  if(active || pending.isEmpty()) return null
  active=true
  return pending.removeFirst()
 }
 fun complete(){active=false}
 fun clear(){pending.clear();active=false}
}
