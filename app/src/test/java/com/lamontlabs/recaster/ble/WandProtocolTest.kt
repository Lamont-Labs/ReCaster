package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class WandProtocolTest {
 @Test fun spell() { assertEquals(WandEvent.Spell("Lumos"),WandProtocol.decode(byteArrayOf(0x24,0,0,5)+ "Lumos".toByteArray())) }
 @Test fun truncated() { assertEquals(WandEvent.Malformed,WandProtocol.decode(byteArrayOf(0x24,0,0,5,65))) }
 @Test fun empty() { assertEquals(WandEvent.Malformed,WandProtocol.decode(byteArrayOf())) }
 @Test fun touch() { assertEquals(WandEvent.Touch(15),WandProtocol.decode(byteArrayOf(0x10,15))) }
 @Test fun motion() { val packet=byteArrayOf(0x2c,1,0,1,-1,-1,0,0,0,0,0,0,0,0,0,8); assertEquals(WandEvent.Motion(1,listOf(Sample(-1,0,0,0,0,2048))),WandProtocol.decode(packet)) }
 @Test fun invalidMotion() { assertEquals(WandEvent.Malformed,WandProtocol.decode(byteArrayOf(0x2c,0,0,1))) }
 @Test fun deviceNames() { assertEquals(DeviceKind.WAND,classifyDevice("MCW-DB32")); assertEquals(DeviceKind.BOX,classifyDevice("MCB-123")); assertEquals(DeviceKind.UNKNOWN,classifyDevice(null)) }
}
