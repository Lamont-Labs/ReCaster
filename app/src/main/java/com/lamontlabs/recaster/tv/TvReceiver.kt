package com.lamontlabs.recaster.tv

import com.lamontlabs.recaster.duel.sameWifiSubnet
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets.US_ASCII
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

internal data class TvScene(val id: Long = 0, val theme: String = "idle", val animal: String = "") {
    fun json() = """{"id":$id,"theme":"$theme","animal":"$animal"}"""
}

internal fun tvSceneFor(spell: String, patronus: String, id: Long): TvScene? =
    when (spell.trim().lowercase(Locale.ROOT)) {
        "incendio" -> TvScene(id, "fireplace")
        "meteolojinx" -> TvScene(id, "storm")
        "expecto patronum" -> TvScene(id, "patronus", safeAnimal(patronus))
        else -> null
    }

internal fun safeAnimal(value: String): String =
    value.trim().take(32).takeIf { it.all { c -> c in 'A'..'Z' || c in 'a'..'z' || c in " -'" } }
        ?.takeUnless { it.equals("Random", true) }.orEmpty()

/**
 * A private-LAN browser receiver, explicitly started by the owner. No TLS on
 * this local link: use only trusted Wi-Fi and never expose the session URL.
 * Activity must call close() on stop or if its selected Wi-Fi network changes.
 */
internal class TvReceiver private constructor(
    private val address: Inet4Address,
    private val prefix: Int,
    private val server: ServerSocket,
    secret: String
) : Closeable {
    // Fragments never enter request targets or Referer headers. The page passes
    // the key in a same-origin authorization header and retains it only in memory.
    val link: String = "http://${address.hostAddress}:${server.localPort}/#$secret"
    private val protocol = TvHttp(secret, server.localPort, address.hostAddress.orEmpty())
    private val deadline = System.nanoTime() + TimeUnit.HOURS.toNanos(1)
    private val lock = Any()
    @Volatile private var activeSocket: Socket? = null
    @Volatile private var scene = TvScene()
    val active: Boolean get() = !server.isClosed && System.nanoTime() - deadline < 0

    private fun startWorker() {
        thread(start = true, isDaemon = true, name = "recaster-tv") {
            try {
                while (active) {
                    val client = try { server.accept() } catch (_: SocketTimeoutException) { continue }
                    client.use { socket ->
                        val peer = socket.inetAddress as? Inet4Address
                        if (peer != null && sameWifiSubnet(address, peer, prefix)) {
                            synchronized(lock) {
                                if (!active) return@use
                                activeSocket = socket
                            }
                            try {
                                socket.soTimeout = 1200
                                val requestDeadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1400)
                                val response = protocol.answer(socket.getInputStream(), scene) {
                                    System.nanoTime() - requestDeadline < 0 && active
                                }
                                if (active) socket.getOutputStream().write(response)
                            } catch (_: java.io.IOException) {
                                // A disconnected or idle browser never terminates the session.
                            } finally {
                                synchronized(lock) { activeSocket = null }
                            }
                        }
                    }
                }
            } catch (_: java.io.IOException) {
                // Network lost or stopped.
            } finally { close() }
        }
    }

    /** Returns false if the receiver is stopped or this spell has no TV scene. */
    @Synchronized fun cast(spell: String, patronus: String = ""): Boolean {
        if (!active) return false
        scene = tvSceneFor(spell, patronus, scene.id + 1) ?: return false
        return true
    }

    override fun close() = synchronized(lock) {
        runCatching { server.close() }
        runCatching { activeSocket?.close() }
        activeSocket = null
    }

    companion object {
        private val rng = SecureRandom()

        /** Supply the private IPv4 address and prefix of the active Wi-Fi network, not cellular. */
        fun start(address: Inet4Address, prefix: Int): TvReceiver {
            require(address.isSiteLocalAddress && prefix in 8..30)
            val secret = ByteArray(20).also(rng::nextBytes).joinToString("") {
                (it.toInt() and 255).toString(16).padStart(2, '0')
            }
            val listener = ServerSocket()
            try {
                listener.bind(InetSocketAddress(address, 0), 4)
                listener.soTimeout = 500
                return TvReceiver(address, prefix, listener, secret).also { it.startWorker() }
            } catch (e: Exception) {
                runCatching { listener.close() }
                throw e
            }
        }
    }
}

internal class TvHttp(secret: String, port: Int, address: String) {
    private val expected = ("Bearer " + secret).toByteArray(US_ASCII)
    private val host = "$address:$port"

    fun answer(input: InputStream, scene: TvScene, permitted: () -> Boolean = { true }): ByteArray {
        val header = readHead(input, permitted) ?: return response(400, "Bad Request")
        val lines = header.split("\r\n")
        val request = lines.first().split(' ')
        if (request.size != 3 || request[2] != "HTTP/1.1") return response(400, "Bad Request")
        if (request[0] != "GET") return response(405, "Method Not Allowed")
        val headers = mutableMapOf<String, String>()
        for (line in lines.drop(1).filter(String::isNotEmpty)) {
            val split = line.indexOf(':')
            if (split <= 0) return response(400, "Bad Request")
            val name = line.substring(0, split).lowercase(Locale.ROOT)
            if (headers.put(name, line.substring(split + 1).trim()) != null)
                return response(400, "Bad Request")
        }
        // Exact IP:port Host helps prevent DNS rebinding from an arbitrary browser origin.
        if (headers["host"] != host || headers.containsKey("transfer-encoding") ||
            headers["content-length"]?.let { it != "0" } == true) return response(400, "Bad Request")
        if (headers["sec-fetch-site"] == "cross-site" && request[1] == "/scene") return response(403, "Forbidden")
        return when (request[1]) {
            "/" -> response(200, "OK", "text/html; charset=utf-8", TV_PAGE, page = true)
            "/scene" -> {
                val auth = headers["authorization"]?.toByteArray(US_ASCII) ?: byteArrayOf()
                if (!MessageDigest.isEqual(expected, auth)) response(401, "Unauthorized")
                else response(200, "OK", "application/json; charset=utf-8", scene.json())
            }
            else -> response(404, "Not Found")
        }
    }

    private fun readHead(input: InputStream, permitted: () -> Boolean): String? {
        val bytes = ByteArrayOutputStream()
        var last = 0
        while (bytes.size() < 4096 && permitted()) {
            val next = input.read()
            if (next == -1 || (next !in 32..126 && next != 13 && next != 10 && next != 9)) return null
            bytes.write(next)
            last = (last shl 8) or next
            if (last == 0x0d0a0d0a) return bytes.toString("US-ASCII")
        }
        return null
    }

    private fun response(code: Int, reason: String, type: String = "text/plain", body: String = reason, page: Boolean = false): ByteArray {
        val content = body.toByteArray(Charsets.UTF_8)
        val csp = if (page)
            "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"
        else "default-src 'none'; frame-ancestors 'none'"
        return ("HTTP/1.1 $code $reason\r\nConnection: close\r\nCache-Control: no-store\r\n" +
            "Content-Length: ${content.size}\r\nContent-Type: $type\r\nContent-Security-Policy: $csp\r\n" +
            "X-Content-Type-Options: nosniff\r\nReferrer-Policy: no-referrer\r\nX-Frame-Options: DENY\r\n\r\n").toByteArray(US_ASCII) + content
    }
}
