package com.lamontlabs.recaster.ble

sealed interface WandEvent {
 data class Spell(val name: String): WandEvent
 data class Touch(val mask: Int): WandEvent
 data class Motion(val sequence: Int, val samples: List<Sample>): WandEvent
 data class Unknown(val opcode: Int): WandEvent
 data object KeepAlive: WandEvent
 data object Malformed: WandEvent
}
data class Sample(val gx: Int,val gy: Int,val gz: Int,val ax: Int,val ay: Int,val az: Int)
object WandProtocol {
 private fun u(b: Byte) = b.toInt() and 255
 private fun word(b: ByteArray,i: Int) = u(b[i]) or (u(b[i+1]) shl 8)
 private fun signed(b: ByteArray,i: Int) = word(b,i).toShort().toInt()
 fun decode(b: ByteArray): WandEvent {
  if(b.isEmpty()) return WandEvent.Malformed
  return when(val op=u(b[0])) {
   1 -> WandEvent.KeepAlive
   0x10 -> if(b.size==2) WandEvent.Touch(u(b[1]) and 15) else WandEvent.Malformed
   0x24 -> if(b.size>=4 && u(b[3])>0 && b.size==4+u(b[3])) WandEvent.Spell(b.copyOfRange(4,b.size).toString(Charsets.UTF_8)) else WandEvent.Malformed
   0x2c -> {
    if(b.size<4 || b.size!=4+12*u(b[3])) WandEvent.Malformed
    else WandEvent.Motion(word(b,1),List(u(b[3])) { n -> val i=4+n*12; Sample(signed(b,i),signed(b,i+2),signed(b,i+4),signed(b,i+6),signed(b,i+8),signed(b,i+10)) })
   }
   else -> WandEvent.Unknown(op)
  }
 }
}
enum class DeviceKind { WAND, BOX, UNKNOWN }
fun classifyDevice(name: String?): DeviceKind = when {
 name?.startsWith("MCW-",ignoreCase=true)==true -> DeviceKind.WAND
 name?.startsWith("MCB-",ignoreCase=true)==true -> DeviceKind.BOX
 else -> DeviceKind.UNKNOWN
}
