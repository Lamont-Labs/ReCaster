package com.lamontlabs.recaster.room

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.roundToInt

internal data class LifxFrame(val type: Int, val source: Int, val sequence: Int, val serial: String, val payload: ByteArray)
internal data class LifxHsbk(val hue: Int, val saturation: Int, val brightness: Int, val kelvin: Int)
internal data class LifxLightState(val color: LifxHsbk, val power: Int, val label: String)

internal object LifxPackets {
    const val PORT = 56700
    const val GET_SERVICE = 2
    const val STATE_SERVICE = 3
    const val GET_VERSION = 32
    const val STATE_VERSION = 33
    const val ACK = 45
    const val GET_COLOR = 101
    const val SET_COLOR = 102
    const val LIGHT_STATE = 107
    const val SET_LIGHT_POWER = 117

    private val expectedResponseSize = mapOf(STATE_SERVICE to 5, STATE_VERSION to 12, LIGHT_STATE to 52, ACK to 0)
    private val requestSizes = mapOf(GET_SERVICE to 0, GET_VERSION to 0, GET_COLOR to 0, SET_COLOR to 13, SET_LIGHT_POWER to 6)
    private val serialFormat = Regex("[0-9a-f]{12}")

    /** Capability allowlist from LIFX/products: vendor 1, single-zone color, no relays, neutral white supported. */
    private val eligibleIds = setOf(
        1, 2, 3, 14, 15, 20, 21, 22, 23, 24, 25, 26, 27, 28,
        29, 30, 33, 36, 37, 40, 43, 44, 45, 46, 49, 52, 53, 59,
        62, 63, 64, 65, 72, 90, 91, 92, 93, 94, 97, 98, 99, 109,
        110, 111, 112, 121, 122, 123, 124, 129, 130, 135, 136, 153, 154, 155,
        156, 163, 164, 165, 166, 167, 168, 169, 170, 175, 178, 179, 180, 181,
        182, 187, 188, 191, 192, 223, 224, 225, 259, 260, 261, 262, 269, 270,
        271, 272, 273, 274, 280, 281, 282, 283, 317, 318
    )
    fun eligibleProduct(product: Int) = product in eligibleIds

    fun request(type: Int, source: Int, sequence: Int, serial: String? = null, payload: ByteArray = byteArrayOf()): ByteArray {
        require(requestSizes[type] == payload.size && source != 0 && source != 1 && sequence in 0..255)
        require(if (type == GET_SERVICE) serial == null else serial != null && serialFormat.matches(serial) && serial != "000000000000")
        val out = empty(36 + payload.size)
        out.putShort(out.capacity().toShort())
        out.putShort((if (serial == null) 0x3400 else 0x1400).toShort())
        out.putInt(source)
        serial?.chunked(2)?.forEach { out.put(it.toInt(16).toByte()) }
        out.position(22)
        out.put(if (type == SET_COLOR || type == SET_LIGHT_POWER) 2.toByte() else 0.toByte())
        out.put(sequence.toByte())
        out.position(32)
        out.putShort(type.toShort())
        out.position(36)
        out.put(payload)
        return out.array()
    }

    fun parse(bytes: ByteArray): LifxFrame? {
        if (bytes.size !in 36..88) return null
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buffer.u16(0) != bytes.size || buffer.u16(2) != 0x1400 || bytes[14] != 0.toByte() || bytes[15] != 0.toByte()) return null
        val type = buffer.u16(32)
        if (expectedResponseSize[type] != bytes.size - 36) return null
        val serial = (8..13).joinToString("") { String.format(Locale.ROOT, "%02x", bytes[it].toInt() and 255) }
        if (serial == "000000000000") return null
        return LifxFrame(type, buffer.getInt(4), bytes[23].toInt() and 255, serial, bytes.copyOfRange(36, bytes.size))
    }

    fun isLanService(frame: LifxFrame): Boolean = frame.type == STATE_SERVICE &&
        frame.payload[0] == 1.toByte() && payload(frame).getInt(1) in 1..65535

    fun lanPort(frame: LifxFrame): Int = payload(frame).getInt(1)

    fun product(frame: LifxFrame): Int? = if (frame.type == STATE_VERSION) {
        val b = payload(frame)
        b.getInt(4).takeIf { b.getInt(0) == 1 && eligibleProduct(it) }
    } else null

    fun lightState(frame: LifxFrame): LifxLightState? = if (frame.type == LIGHT_STATE) {
        val b = payload(frame)
        val clean = frame.payload.copyOfRange(12, 44).toString(Charsets.UTF_8).substringBefore('\u0000')
            .filterNot { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }
            .trim()
        LifxLightState(LifxHsbk(b.u16(0), b.u16(2), b.u16(4), b.u16(6)), b.u16(10), clean)
    } else null

    fun colorPayload(color: LifxHsbk, duration: Int): ByteArray {
        require(duration in 0..3_000)
        return empty(13).put(0.toByte()).putShort(color.hue.toShort()).putShort(color.saturation.toShort())
            .putShort(color.brightness.toShort()).putShort(color.kelvin.toShort()).putInt(duration).array()
    }

    fun powerPayload(on: Boolean, duration: Int): ByteArray {
        require(duration in 0..3_000)
        return empty(6).putShort((if (on) 65535 else 0).toShort()).putInt(duration).array()
    }

    /** LIFX hue maps a full turn over 16 bits; keep current brightness if the scene only specifies hue. */
    fun sceneColor(current: LifxHsbk, step: RoomStep): LifxHsbk {
        val level = step.brightness?.let { (it * 65535 / 100.0).roundToInt() } ?: current.brightness
        val rgb = step.color ?: return current.copy(brightness = level)
        val hi = maxOf(rgb.red, rgb.green, rgb.blue)
        val lo = minOf(rgb.red, rgb.green, rgb.blue)
        val delta = hi - lo
        val wheel = when {
            delta == 0 -> 0.0
            hi == rgb.red -> (rgb.green - rgb.blue).toDouble() / delta
            hi == rgb.green -> 2 + (rgb.blue - rgb.red).toDouble() / delta
            else -> 4 + (rgb.red - rgb.green).toDouble() / delta
        }
        val hue = (((wheel + 6) % 6) / 6 * 65536).roundToInt() and 65535
        val saturation = if (hi == 0) 0 else (delta.toDouble() / hi * 65535).roundToInt()
        return LifxHsbk(hue, saturation, level, if (saturation == 0) 3500 else current.kelvin)
    }

    private fun empty(size: Int) = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
    private fun payload(frame: LifxFrame) = ByteBuffer.wrap(frame.payload).order(ByteOrder.LITTLE_ENDIAN)
    private fun ByteBuffer.u16(offset: Int) = getShort(offset).toInt() and 65535
}
