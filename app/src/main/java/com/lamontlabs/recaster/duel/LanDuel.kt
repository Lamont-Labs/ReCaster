package com.lamontlabs.recaster.duel

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val rng = SecureRandom()
private val hex = "0123456789abcdef"
private fun ByteArray.toHex() = buildString(size * 2) {
    for (b in this@toHex) {
        val v = b.toInt() and 255
        append(hex[v shr 4]); append(hex[v and 15])
    }
}
private fun String.hexBytes(length: Int): ByteArray? {
    if (this.length != length * 2 || any { it !in hex }) return null
    return ByteArray(length) { i -> (hex.indexOf(this[i * 2]) * 16 + hex.indexOf(this[i * 2 + 1])).toByte() }
}
private fun bytes(length: Int) = ByteArray(length).also(rng::nextBytes)

internal data class DuelInvite(val address: Inet4Address, val port: Int, private val secret: String) {
    init { require(address.isSiteLocalAddress && port in 1..65535 && secret.hexBytes(16) != null) }

    fun encode() = "RC1|${address.hostAddress}|${port}|${secret}"
    fun key(): ByteArray = requireNotNull(secret.hexBytes(16))
    override fun toString() = "DuelInvite(redacted)"

    companion object {
        fun create(address: Inet4Address, port: Int) = DuelInvite(address, port, bytes(16).toHex())

        fun parse(text: String): DuelInvite? {
            val parts = text.trim().takeIf { it.length <= 80 }?.split('|') ?: return null
            if (parts.size != 4 || parts[0] != "RC1") return null
            val fields = parts[1].split('.')
            if (fields.size != 4 || fields.any { it.isEmpty() || it.length > 3 || it.any { c -> c !in '0'..'9' } }) return null
            val octets = fields.map { it.toInt() }
            if (octets.any { it !in 0..255 }) return null
            val address = InetAddress.getByAddress(octets.map(Int::toByte).toByteArray()) as Inet4Address
            val port = parts[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            return if (address.isSiteLocalAddress && parts[3].hexBytes(16) != null) DuelInvite(address, port, parts[3]) else null
        }
    }
}

internal fun sameWifiSubnet(first: Inet4Address, second: Inet4Address, prefix: Int): Boolean {
    if (prefix !in 8..30 || !first.isSiteLocalAddress || !second.isSiteLocalAddress) return false
    val a = first.address; val b = second.address
    for (i in 0..3) {
        val bits = (prefix - i * 8).coerceIn(0, 8)
        val mask = if (bits == 0) 0 else (255 shl (8 - bits)) and 255
        if ((a[i].toInt() and mask) != (b[i].toInt() and mask)) return false
    }
    return true
}

internal enum class DuelSide { HOST, GUEST }
internal data class WifiScores(val rounds: Int = 0, val host: Int = 0, val guest: Int = 0) {
    init {
        require(rounds in 0..5 && host in 0..3 && guest in 0..3 && host + guest <= rounds)
        require(host < 3 || guest < 3)
    }
    val winner: DuelSide? get() = when {
        host == 3 -> DuelSide.HOST
        guest == 3 -> DuelSide.GUEST
        else -> null
    }
    val finished get() = winner != null || rounds == 5
    fun record(side: DuelSide?): WifiScores = if (finished) this else WifiScores(
        rounds + 1, host + if (side == DuelSide.HOST) 1 else 0,
        guest + if (side == DuelSide.GUEST) 1 else 0
    )
}

internal data class WifiRound(val number: Int, val spell: Int, val opensAt: Long, val closesAt: Long) {
    fun accepts(round: Int, spell: Int, now: Long) =
        this.number == round && this.spell == spell && now in opensAt until closesAt
}

/** One bounded TCP connection. Authenticate both endpoints and every sequenced frame. */
internal class DuelWire private constructor(
    private val input: InputStream, private val output: OutputStream, private val key: ByteArray,
    private val session: String, private val sendRole: String, private val receiveRole: String
) {
    private var sent = 0L
    private var received = 0L

    @Synchronized fun send(payload: String) {
        require(payload.length in 1..384 && payload.all { it in '!'..'~' && it != '|' })
        val body = "${++sent}|${payload}"
        output.line("$body|${mac(key, "$session|$sendRole|$body").toHex()}")
    }

    fun receive(): String {
        val line = input.line()
        val parts = line.split('|')
        require(parts.size == 3 && parts[1].length in 1..384)
        require(parts[0].toLongOrNull() == received + 1)
        val expected = mac(key, "$session|$receiveRole|${parts[0]}|${parts[1]}")
        require(equalTag(expected, parts[2]))
        received++
        return parts[1]
    }

    companion object {
        fun open(socket: Socket, side: DuelSide, key: ByteArray): DuelWire {
            require(key.size == 16)
            socket.soTimeout = 5_000
            socket.tcpNoDelay = true
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val hostNonce: String
            val guestNonce: String
            if (side == DuelSide.HOST) {
                hostNonce = bytes(16).toHex()
                output.line("RC1|$hostNonce")
                val reply = input.line().split('|')
                require(reply.size == 3 && reply[0] == "RC1" && reply[1].hexBytes(16) != null)
                guestNonce = reply[1]
                require(equalTag(mac(key, "RC1|guest|$hostNonce|$guestNonce"), reply[2]))
                output.line(mac(key, "RC1|host|$hostNonce|$guestNonce").toHex())
            } else {
                val hello = input.line().split('|')
                require(hello.size == 2 && hello[0] == "RC1" && hello[1].hexBytes(16) != null)
                hostNonce = hello[1]; guestNonce = bytes(16).toHex()
                output.line("RC1|$guestNonce|${mac(key, "RC1|guest|$hostNonce|$guestNonce").toHex()}")
                require(equalTag(mac(key, "RC1|host|$hostNonce|$guestNonce"), input.line()))
            }
            socket.soTimeout = 180_000
            val local = if (side == DuelSide.HOST) "host" else "guest"
            val remote = if (side == DuelSide.HOST) "guest" else "host"
            return DuelWire(input, output, key.copyOf(), "RC1|$hostNonce|$guestNonce", local, remote)
        }
    }
}

private fun mac(key: ByteArray, value: String) = Mac.getInstance("HmacSHA256").run {
    init(SecretKeySpec(key, "HmacSHA256"))
    doFinal(value.toByteArray(StandardCharsets.US_ASCII))
}
private fun equalTag(expected: ByteArray, tag: String) =
    tag.hexBytes(expected.size)?.let { MessageDigest.isEqual(expected, it) } ?: false
private fun OutputStream.line(value: String) {
    write(value.toByteArray(StandardCharsets.US_ASCII)); write(10); flush()
}
private fun InputStream.line(): String {
    val result = StringBuilder()
    while (result.length < 512) {
        val b = read()
        if (b == -1) throw EOFException()
        if (b == 10) return result.toString()
        require(b in 33..126)
        result.append(b.toChar())
    }
    error("Invalid duel frame length")
}

/** Foreground-only transport; no discovery, uploads, background service or Internet listener. */
internal class DuelLink(
    private val onInvite: (DuelInvite) -> Unit, private val onConnected: () -> Unit,
    private val onPayload: (String) -> Unit, private val onClosed: () -> Unit
) : AutoCloseable {
    private val reader = Executors.newSingleThreadExecutor()
    private val writer = Executors.newSingleThreadExecutor()
    @Volatile private var socket: Socket? = null
    @Volatile private var listener: ServerSocket? = null
    @Volatile private var wire: DuelWire? = null
    @Volatile private var closed = false

    fun host(address: Inet4Address, prefix: Int) = reader.execute {
        try {
            ServerSocket().use { server ->
                listener = server
                if (closed) return@execute
                server.bind(InetSocketAddress(address, 0), 1)
                server.soTimeout = 20_000
                val invite = DuelInvite.create(address, server.localPort)
                onInvite(invite)
                val deadline = System.nanoTime() + 120_000_000_000L
                while (!closed && System.nanoTime() < deadline) {
                    val peer = try { server.accept() } catch (_: java.net.SocketTimeoutException) { continue }
                    try {
                        socket = peer
                        val ip = peer.inetAddress as? Inet4Address
                        if (closed || ip == null || !sameWifiSubnet(address, ip, prefix)) continue
                        val authenticated = try { DuelWire.open(peer, DuelSide.HOST, invite.key()) } catch (_: Exception) { continue }
                        server.close()
                        listen(authenticated)
                        return@execute
                    } finally { peer.close(); socket = null }
                }
            }
        } catch (_: Exception) { /* report closure without leaking network metadata */ }
        finally { if (!closed) { close(); onClosed() } }
    }

    fun join(invite: DuelInvite, newSocket: () -> Socket) = reader.execute {
        try {
            newSocket().use { peer ->
                socket = peer
                if (closed) return@execute
                peer.connect(InetSocketAddress(invite.address, invite.port), 6_000)
                listen(DuelWire.open(peer, DuelSide.GUEST, invite.key()))
            }
        } catch (_: Exception) { /* report closure without leaking invite secrets */ }
        finally { if (!closed) { close(); onClosed() } }
    }

    private fun listen(authenticated: DuelWire) {
        if (closed) return
        wire = authenticated
        onConnected()
        while (!closed) onPayload(authenticated.receive())
    }

    fun send(payload: String) {
        if (closed) return
        try {
            writer.execute {
                try { wire?.send(payload) }
                catch (_: Exception) { if (!closed) { close(); onClosed() } }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) { }
    }

    @Synchronized override fun close() {
        if (closed) return
        closed = true
        runCatching { socket?.close() }
        runCatching { listener?.close() }
        wire = null
        reader.shutdown()
        writer.shutdownNow()
    }
}
