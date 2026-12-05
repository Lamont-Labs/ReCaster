package com.lamontlabs.recaster.room

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.security.SecureRandom
import kotlin.math.roundToInt

/** A network supplied by the active Wi-Fi LinkProperties, not by a text or remote invite. */
class LifxSubnet(val localAddress: Inet4Address, val prefixLength: Int) {
    private val local = localAddress.asBits()
    private val mask = if (prefixLength in 1..32) 0xffffffffL shl (32 - prefixLength) and 0xffffffffL else 0
    private val network = local and mask
    private val end = network or (mask xor 0xffffffffL)
    val broadcast: Inet4Address get() = address(end)

    init {
        require(prefixLength in 8..30 && local != network && local != end && privateBlock(network) != 0 &&
            privateBlock(network) == privateBlock(end)) { "LIFX needs a private, broadcast-capable IPv4 Wi-Fi subnet." }
    }

    fun containsPeer(candidate: InetAddress): Boolean {
        if (candidate !is Inet4Address) return false
        val bits = candidate.asBits()
        return bits > network && bits < end && bits != local
    }

    private fun privateBlock(bits: Long): Int = when {
        bits ushr 24 == 10L -> 1
        bits ushr 20 == 0xac1L -> 2
        bits ushr 16 == 0xc0a8L -> 3
        else -> 0
    }

    private fun address(bits: Long): Inet4Address =
        InetAddress.getByAddress(ByteArray(4) { (bits ushr (24 - it * 8)).toByte() }) as Inet4Address

    private fun Inet4Address.asBits(): Long = address.fold(0L) { bits, byte -> (bits shl 8) or (byte.toLong() and 255) }
}

data class LifxBulb(val id: String, val label: String, val productId: Int)
data class LifxPlayback(val acknowledged: Set<String>, val notAcknowledged: Set<String>, val cancelled: Boolean)

/**
 * Run on an IO worker. Use only a trusted, private Wi-Fi network: classic LIFX LAN UDP is
 * unauthenticated. There is no public endpoint, cloud API, background scan or remote fallback.
 * A fresh explicit scan is required per Wi-Fi session; keep this instance in memory only.
 */
class LifxLan(
    private val subnet: LifxSubnet,
    private val bindNetwork: (DatagramSocket) -> Unit = {}
) {
    private data class Endpoint(val id: String, val ip: InetAddress, val port: Int)
    private data class Verified(val endpoint: Endpoint, val bulb: LifxBulb)
    private val source = SecureRandom().let { r -> generateSequence { r.nextInt() }.first { it != 0 && it != 1 } }
    private var sequence = 0
    private var nextSelection = emptyMap<String, Verified>()
    private var scannedAt = Long.MIN_VALUE

    /** Call after the user taps Scan. Broadcast discovery is read-only; no state is changed. */
    @Synchronized
    fun scan(shouldContinue: () -> Boolean): List<LifxBulb> {
        nextSelection = emptyMap()
        scannedAt = Long.MIN_VALUE
        if (!shouldContinue()) return emptyList()
        val eligible = linkedMapOf<String, Verified>()
        socket().use { sock ->
            val discoverySequence = nextSequence()
            val bytes = LifxPackets.request(LifxPackets.GET_SERVICE, source, discoverySequence)
            sock.send(DatagramPacket(bytes, bytes.size, subnet.broadcast, LifxPackets.PORT))
            val responses = linkedMapOf<String, Endpoint>()
            val conflicted = mutableSetOf<String>()
            val deadline = now() + 700
            while (now() < deadline && responses.size < 16 && shouldContinue()) {
                val incoming = receive(sock, deadline) ?: break
                val (frame, packet) = incoming
                if (!LifxPackets.isLanService(frame) || frame.sequence != discoverySequence || !subnet.containsPeer(packet.address)) continue
                val peer = Endpoint(frame.serial, packet.address, LifxPackets.lanPort(frame))
                if (peer.id in conflicted) continue
                val previous = responses.putIfAbsent(peer.id, peer)
                if (previous != null && previous != peer) {
                    conflicted += peer.id
                    responses.remove(peer.id)
                }
            }
            for (peer in responses.values) {
                if (!shouldContinue()) break
                val product = exchange(sock, peer, LifxPackets.GET_VERSION, LifxPackets.STATE_VERSION, shouldContinue = shouldContinue)
                    ?.let(LifxPackets::product) ?: continue
                val state = getColor(sock, peer, shouldContinue) ?: continue
                eligible[peer.id] = Verified(peer, LifxBulb(peer.id, state.label.ifBlank { "LIFX ${peer.id.takeLast(6)}" }, product))
            }
        }
        if (!shouldContinue()) return emptyList()
        scannedAt = now()
        nextSelection = eligible
        return eligible.values.map { it.bulb }.sortedWith(compareBy({ it.label.lowercase(java.util.Locale.ROOT) }, { it.id }))
    }

    /**
     * selectedIds are the bulbs the user checked from the current scan. Claims only packet
     * acknowledgement (not visible effect). Rejects missing or stale selections as a whole.
     */
    @Synchronized
    fun play(spell: String, selectedIds: Set<String>, shouldContinue: () -> Boolean, colovaria: RoomRgb? = null): LifxPlayback {
        val selection = selectedIds.toSet()
        require(selection.size <= 6) { "Select up to six LIFX bulbs." }
        val targets = RoomTargets(listOf("light.native_lifx"))
        // Reuse the light-only choreography. This synthetic entity name never goes on the network.
        val steps = if (colovaria == null) RoomScenes.plan(spell, targets) else RoomScenes.plan(spell, targets, colovaria)
        if (steps.isEmpty() || selection.isEmpty()) return LifxPlayback(emptySet(), emptySet(), false)
        if (!shouldContinue()) return LifxPlayback(emptySet(), selection, true)
        if (scannedAt == Long.MIN_VALUE || now() - scannedAt > 20 * 60_000L || !nextSelection.keys.containsAll(selection)) {
            return LifxPlayback(emptySet(), selection, false)
        }
        val completed = linkedSetOf<String>()
        socket().use { sock ->
            val states = linkedMapOf<Endpoint, LifxLightState>()
            // Revalidate serial, endpoint and allowed product before any writes.
            for (id in selection) {
                if (!shouldContinue()) break
                val verified = nextSelection.getValue(id)
                val peer = verified.endpoint
                val actual = exchange(sock, peer, LifxPackets.GET_VERSION, LifxPackets.STATE_VERSION, shouldContinue = shouldContinue)
                    ?.let(LifxPackets::product)
                val state = if (actual == verified.bulb.productId) getColor(sock, peer, shouldContinue) else null
                if (state != null) states[peer] = state
            }
            val result = playRoomSteps(steps, shouldContinue, Thread::sleep) { step ->
                val duration = ((step.transitionSeconds ?: 0.0) * 1000).roundToInt()
                for ((peer, state) in states.toMap()) {
                    if (!shouldContinue()) break
                    val off = step.service == RoomService.LIGHT_OFF
                    val color = LifxPackets.sceneColor(state.color, step)
                    val acceptedColor = off || exchange(sock, peer, LifxPackets.SET_COLOR, LifxPackets.ACK,
                        LifxPackets.colorPayload(color, duration), shouldContinue) != null
                    val acceptedPower = when {
                        !acceptedColor -> false
                        !off && state.power > 0 -> true
                        else -> exchange(sock, peer, LifxPackets.SET_LIGHT_POWER, LifxPackets.ACK,
                            LifxPackets.powerPayload(!off, duration), shouldContinue) != null
                    }
                    if (acceptedPower) {
                        states[peer] = LifxLightState(color, if (off) 0 else 65535, state.label)
                    } else {
                        states.remove(peer)
                    }
                }
                true
            }
            if (result == RoomPlayback.SENT && shouldContinue()) completed.addAll(states.keys.map { it.id })
        }
        return LifxPlayback(completed, selection - completed, !shouldContinue())
    }

    private fun getColor(sock: DatagramSocket, peer: Endpoint, active: () -> Boolean): LifxLightState? =
        exchange(sock, peer, LifxPackets.GET_COLOR, LifxPackets.LIGHT_STATE, shouldContinue = active)?.let(LifxPackets::lightState)

    private fun exchange(
        sock: DatagramSocket, peer: Endpoint, request: Int, expected: Int, payload: ByteArray = byteArrayOf(),
        shouldContinue: () -> Boolean
    ): LifxFrame? {
        if (!shouldContinue() || !subnet.containsPeer(peer.ip)) return null
        val seq = nextSequence()
        val bytes = LifxPackets.request(request, source, seq, peer.id, payload)
        sock.send(DatagramPacket(bytes, bytes.size, peer.ip, peer.port))
        val deadline = now() + 260
        while (now() < deadline && shouldContinue()) {
            val (frame, packet) = receive(sock, deadline) ?: break
            if (frame.type == expected && frame.sequence == seq && frame.serial == peer.id &&
                packet.address == peer.ip && packet.port == peer.port) return frame
        }
        return null
    }

    private fun receive(sock: DatagramSocket, deadline: Long): Pair<LifxFrame, DatagramPacket>? {
        while (now() < deadline) {
            sock.soTimeout = (deadline - now()).coerceAtLeast(1).toInt()
            val buf = ByteArray(128)
            val pkt = DatagramPacket(buf, buf.size)
            try { sock.receive(pkt) } catch (_: SocketTimeoutException) { return null }
            if (!subnet.containsPeer(pkt.address)) continue
            val frame = LifxPackets.parse(buf.copyOf(pkt.length)) ?: continue
            if (frame.source == source) return frame to pkt
        }
        return null
    }

    private fun socket(): DatagramSocket = DatagramSocket(null).apply {
        try {
            broadcast = true
            bind(InetSocketAddress(subnet.localAddress, 0))
            // Android passes Network::bindSocket so offline Wi-Fi still owns the route.
            bindNetwork(this)
        } catch (e: Exception) { close(); throw e }
    }

    private fun nextSequence(): Int = sequence.also { sequence = (sequence + 1) and 255 }
    private fun now(): Long = System.nanoTime() / 1_000_000
}
