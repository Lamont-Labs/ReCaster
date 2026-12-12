package com.lamontlabs.recaster.room

import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class LifxLanTest {
    private val serial = "d073d50102ab"
    private val source = 0x11223344

    @Test fun getServiceBroadcastHeaderMatchesSpec() {
        val packet = LifxPackets.request(LifxPackets.GET_SERVICE, source, 137)
        val expected = "240000344433221100000000000000000000000000000089000000000000000002000000"
        assertEquals(expected, packet.joinToString("") { "%02x".format(it.toInt() and 255) })
    }

    @Test fun targetedPowerPacketRequestsOnlyAcknowledgement() {
        val payload = LifxPackets.powerPayload(true, 1500)
        val packet = LifxPackets.request(LifxPackets.SET_LIGHT_POWER, source, 255, serial, payload)
        assertEquals(42, packet.size)
        assertEquals(0x14, packet[3].toInt())
        assertEquals(2, packet[22].toInt())
        assertEquals(0xff, packet[23].toInt() and 255)
        assertEquals(117, packet[32].toInt())
        assertArrayEquals(byteArrayOf(-1, -1, -36, 5, 0, 0), packet.copyOfRange(36, 42))
        assertThrows(IllegalArgumentException::class.java) {
            LifxPackets.request(LifxPackets.SET_LIGHT_POWER, source, 1, null, payload)
        }
        assertThrows(IllegalArgumentException::class.java) {
            LifxPackets.request(LifxPackets.GET_COLOR, source, 1, "000000000000")
        }
    }

    @Test fun serviceAndLightResponsesRequireExactSizesAndKnownMessageType() {
        val service = response(3, 5).apply {
            put(36, 1.toByte())
            putInt(37, 56700)
        }
        val parsed = requireNotNull(LifxPackets.parse(service.array()))
        assertEquals(serial, parsed.serial)
        assertEquals(source, parsed.source)
        assertEquals(54, parsed.sequence)
        assertTrue(LifxPackets.isLanService(parsed))
        assertEquals(56700, LifxPackets.lanPort(parsed))
        assertNull(LifxPackets.parse(service.array().copyOf(40)))
        assertNull(LifxPackets.parse(service.array() + 0.toByte()))
        service.put(3, 0.toByte())
        assertNull(LifxPackets.parse(service.array()))
        assertNull(LifxPackets.parse(response(999, 0).array()))
        assertNull(LifxPackets.parse(response(107, 51).array()))
        assertNull(LifxPackets.parse(response(45, 1).array()))
        assertNotNull(LifxPackets.parse(response(45, 0).array()))
    }

    @Test fun allowlistRejectsUnknownVendorsRelaysAndUnsupportedModels() {
        fun version(vendor: Int, product: Int) = requireNotNull(LifxPackets.parse(response(33, 12).apply {
            putInt(36, vendor)
            putInt(40, product)
        }.array()))
        assertEquals(49, LifxPackets.product(version(1, 49)))
        assertEquals(93, LifxPackets.product(version(1, 93)))
        assertNull(LifxPackets.product(version(1, 70)))
        assertNull(LifxPackets.product(version(1, 31)))
        assertNull(LifxPackets.product(version(1, 61)))
        assertNull(LifxPackets.product(version(1, 65535)))
        assertNull(LifxPackets.product(version(2, 49)))
    }

    @Test fun lightStateParsesHsbkPowerAndLabelFromExpectedOffsets() {
        val state = response(107, 52)
        listOf(123, 65535, 32768, 3700, 0, 65535).forEachIndexed { i, n -> state.putShort(36 + (2 * i), n.toShort()) }
        state.position(48)
        state.put("Table\n lamp".toByteArray())
        val value = requireNotNull(LifxPackets.lightState(requireNotNull(LifxPackets.parse(state.array()))))
        assertEquals(LifxHsbk(123, 65535, 32768, 3700), value.color)
        assertEquals(65535, value.power)
        assertEquals("Table lamp", value.label)
    }

    @Test fun sceneColorPreservesBrightnessAndEncodesWhiteAndPrimaryColors() {
        val targets = RoomTargets(listOf("light.native_lifx"))
        val current = LifxHsbk(200, 300, 12000, 4300)
        fun encode(rgb: RoomRgb): LifxHsbk = LifxPackets.sceneColor(current, RoomScenes.plan("Colovaria", targets, rgb).single())
        assertEquals(LifxHsbk(0, 65535, 12000, 4300), encode(RoomRgb(255, 0, 0)))
        assertEquals(21845, encode(RoomRgb(0, 255, 0)).hue)
        assertEquals(43691, encode(RoomRgb(0, 0, 255)).hue)
        assertEquals(LifxHsbk(0, 0, 12000, 3500), encode(RoomRgb(255, 255, 255)))
        val payload = LifxPackets.colorPayload(encode(RoomRgb(255, 0, 0)), 850)
        assertEquals(13, payload.size)
        assertEquals(0, payload[0].toInt())
        assertEquals(4300, ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN).getShort(7).toInt() and 65535)
        assertEquals(850, ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN).getInt(9))
        assertThrows(IllegalArgumentException::class.java) { LifxPackets.colorPayload(current, 10_000) }
    }

    @Test fun subnetLimitsPreventBroadcastAddressAndCrossSubnetMutations() {
        val subnet = LifxSubnet(ip(192, 168, 4, 34), 27)
        assertEquals("192.168.4.63", subnet.broadcast.hostAddress)
        assertTrue(subnet.containsPeer(ip(192, 168, 4, 37)))
        assertFalse(subnet.containsPeer(ip(192, 168, 4, 32)))
        assertFalse(subnet.containsPeer(ip(192, 168, 4, 34)))
        assertFalse(subnet.containsPeer(ip(192, 168, 4, 63)))
        assertFalse(subnet.containsPeer(ip(192, 168, 4, 65)))
        assertFalse(subnet.containsPeer(ip(8, 8, 8, 8)))
        assertThrows(IllegalArgumentException::class.java) { LifxSubnet(ip(8, 8, 8, 8), 24) }
        assertThrows(IllegalArgumentException::class.java) { LifxSubnet(ip(192, 168, 4, 34), 8) }
        assertTrue(LifxSubnet(ip(172, 18, 0, 2), 16).containsPeer(ip(172, 18, 0, 8)))
        assertTrue(LifxSubnet(ip(10, 3, 0, 2), 24).containsPeer(ip(10, 3, 0, 8)))
    }

    @Test fun noSocketBeforeExplicitDiscoveryOrWhenDisabledOrUnsupported() {
        val controller = LifxLan(LifxSubnet(ip(10, 112, 3, 8), 24))
        val picked = setOf(serial)
        assertTrue(controller.scan { false }.isEmpty())
        assertEquals(picked, controller.play("Lumos", picked, { true }).notAcknowledged)
        assertTrue(controller.play("Lumos", picked, { false }).cancelled)
        val unrelated = controller.play("Locomotor", picked, { true })
        assertTrue(unrelated.acknowledged.isEmpty() && unrelated.notAcknowledged.isEmpty())
    }

    private fun ip(a: Int, b: Int, c: Int, d: Int): Inet4Address =
        InetAddress.getByAddress(byteArrayOf(a.toByte(), b.toByte(), c.toByte(), d.toByte())) as Inet4Address

    private fun response(type: Int, payloadLength: Int): ByteBuffer {
        val buffer = ByteBuffer.allocate(36 + payloadLength).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putShort(buffer.capacity().toShort()).putShort(0x1400.toShort()).putInt(source)
        serial.chunked(2).forEach { buffer.put(it.toInt(16).toByte()) }
        buffer.put(23, 54.toByte())
        buffer.putShort(32, type.toShort())
        return buffer
    }
}
