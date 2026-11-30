package com.lamontlabs.recaster.ble

class VirtualWand(private val onEvent: (WandEvent)->Unit, private val onBattery: (Int)->Unit, private val onStatus: (String)->Unit) {
 var connected=false
  private set
 private var sequence=0
 fun connect() { connected=true; sequence=0; onStatus("Simulator connected"); onBattery(100) }
 fun disconnect() { connected=false; onStatus("Simulator disconnected") }
 private fun emit(packet: ByteArray) { check(connected); onEvent(WandProtocol.decode(packet)) }
 fun cast(name: String) {
  val bytes=name.toByteArray(Charsets.UTF_8)
  require(bytes.size in 1..255)
  emit(byteArrayOf(0x24,0,0,bytes.size.toByte())+bytes)
 }
 fun touch(mask: Int) { require(mask in 0..15); emit(byteArrayOf(0x10,mask.toByte())) }
 fun battery(level: Int) { check(connected); require(level in 0..100); onBattery(level) }
 fun keepAlive() { emit(byteArrayOf(1)) }
 fun motion(samples: List<Sample>) {
  require(samples.size in 1..19)
  val packet=ArrayList<Byte>()
  packet.addAll(listOf(0x2c.toByte(),sequence.toByte(),(sequence shr 8).toByte(),samples.size.toByte()))
  for(s in samples) for(v in listOf(s.gx,s.gy,s.gz,s.ax,s.ay,s.az)) {
   require(v in -32768..32767)
   packet.add(v.toByte()); packet.add((v shr 8).toByte())
  }
  emit(packet.toByteArray()); sequence=(sequence+1) and 65535
 }
}
