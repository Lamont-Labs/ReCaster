package com.lamontlabs.recaster.room

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URL
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlin.math.pow

internal fun hueAddress(value: String, ownIp: Inet4Address, prefix: Int): Inet4Address {
    val parts = value.trim().split('.')
    require(parts.size == 4 && parts.all {
        it.length in 1..3 && it.all { digit -> digit in '0'..'9' } && it.toInt() in 0..255
    })
    val peer = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray()) as Inet4Address
    require(LifxSubnet(ownIp, prefix).containsPeer(peer))
    return peer
}

internal val hueIdPattern = Regex("[0-9a-f]{16}", RegexOption.IGNORE_CASE)
private val hueLightId = Regex("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
private val hueKey = Regex("[A-Za-z0-9_-]{16,128}")

internal class HueCredential(val bridgeId: String, val address: String, val key: String) {
    init {
        require(hueIdPattern.matches(bridgeId) && address.length in 7..15 && hueKey.matches(key))
    }
}

internal data class HueLight(val id: String, val name: String, val color: Boolean, val dimming: Boolean)
internal class HueLinkButtonRequired : IllegalStateException()
internal class HueAuthorizationRejected : IllegalStateException()

internal fun hueRoots(input: InputStream): X509TrustManager {
    val roots = input.use { CertificateFactory.getInstance("X.509").generateCertificates(it) }
    check(roots.size == 2)
    val store = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
        load(null, null)
        roots.forEachIndexed { index, root -> setCertificateEntry("hue-$index", root) }
    }
    val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
    return trust.trustManagers.filterIsInstance<X509TrustManager>().single()
}

internal fun hueCertificateId(distinguishedName: String): String? =
    distinguishedName.split(',').map(String::trim)
        .singleOrNull { it.startsWith("CN=", ignoreCase = true) }
        ?.substring(3)?.takeIf(hueIdPattern::matches)?.lowercase(Locale.ROOT)

/** Validate the Hue chain and binding before the HTTP client can write a key. */
internal class HueBridgeTrust(
    private val roots: X509TrustManager,
    private val expectedId: String?
) : X509TrustManager {
    override fun getAcceptedIssuers(): Array<X509Certificate> = roots.acceptedIssuers
    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
        roots.checkClientTrusted(chain, authType)

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
        roots.checkServerTrusted(chain, authType)
        val actual = chain.firstOrNull()?.let { hueCertificateId(it.subjectX500Principal.name) }
        if (actual == null || expectedId != null && actual != expectedId) throw CertificateException("Hue Bridge identity mismatch")
    }

    fun socketFactory(): SSLSocketFactory =
        SSLContext.getInstance("TLS").apply { init(null, arrayOf(this@HueBridgeTrust), null) }.socketFactory
}

internal data class HueReply(val text: String, val verifiedBridgeId: String)
internal fun interface HueTransport {
    fun request(
        method: String, path: String, expectedBridgeId: String?, key: String?, payload: JSONObject?
    ): HueReply
}

internal class HueHttpsTransport(
    private val address: Inet4Address,
    private val roots: X509TrustManager,
    private val open: (URL) -> HttpsURLConnection
) : HueTransport {
    override fun request(
        method: String, path: String, expectedBridgeId: String?, key: String?, payload: JSONObject?
    ): HueReply {
        require(path == "/api/config" || path == "/api" || path == "/clip/v2/resource/light" ||
            path.removePrefix("/clip/v2/resource/light/").let(hueLightId::matches))
        require(key == null || hueKey.matches(key) && expectedBridgeId != null)
        val connection = open(URL("https", address.hostAddress, 443, path))
        try {
            connection.sslSocketFactory = HueBridgeTrust(roots, expectedBridgeId).socketFactory()
            // The manufacturer's rooted bridge certificate names the bridge ID rather than its DHCP IP.
            // No credential is sent until this TLS session proves the previously verified bridge ID.
            connection.setHostnameVerifier { _, session ->
                val actual = runCatching { hueCertificateId(session.peerPrincipal.name) }.getOrNull()
                actual != null && (expectedBridgeId == null || actual == expectedBridgeId)
            }
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 3_000
            connection.readTimeout = 3_000
            connection.useCaches = false
            connection.requestMethod = method
            connection.setRequestProperty("Connection", "close")
            connection.setRequestProperty("Accept", "application/json")
            key?.let { connection.setRequestProperty("hue-application-key", it) }
            if (payload != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val bytes = payload.toString().toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            if (status == 401 || status == 403) throw HueAuthorizationRejected()
            check(status in 200..299)
            val cert = connection.serverCertificates.firstOrNull() as? X509Certificate
            val id = checkNotNull(cert?.let { hueCertificateId(it.subjectX500Principal.name) })
            check(expectedBridgeId == null || id == expectedBridgeId)
            val text = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    check(output.size() + count <= 512 * 1024)
                    output.write(buffer, 0, count)
                }
                output.toString("UTF-8")
            }
            return HueReply(text, id)
        } finally {
            connection.disconnect()
        }
    }
}

internal class HueBridge(private val transport: HueTransport) {
    fun identify(): String {
        val reply = transport.request("GET", "/api/config", null, null, null)
        val reported = JSONObject(reply.text).getString("bridgeid").lowercase(Locale.ROOT)
        check(hueIdPattern.matches(reported) && reported == reply.verifiedBridgeId)
        return reported
    }

    fun pair(id: String, address: String): HueCredential {
        require(hueIdPattern.matches(id))
        val payload = JSONObject().put("devicetype", "recaster#android")
        val reply = transport.request("POST", "/api", id, null, payload)
        check(reply.verifiedBridgeId == id)
        val item = JSONArray(reply.text).getJSONObject(0)
        if (item.optJSONObject("error")?.optInt("type") == 101) throw HueLinkButtonRequired()
        return HueCredential(id, address, item.getJSONObject("success").getString("username"))
    }

    fun lights(auth: HueCredential): List<HueLight> {
        val data = checkedData(transport.request("GET", "/clip/v2/resource/light", auth.bridgeId, auth.key, null), auth)
        return (0 until data.length()).mapNotNull { index ->
            val light = data.getJSONObject(index)
            val id = light.optString("id")
            if (light.optString("type") != "light" || !hueLightId.matches(id) || !light.has("on")) return@mapNotNull null
            val label = light.optJSONObject("metadata")?.optString("name").orEmpty()
                .filterNot { it.isISOControl() }.trim().take(80)
            HueLight(id, label.ifBlank { "Hue " + id.takeLast(4) }, light.optJSONObject("color") != null,
                light.optJSONObject("dimming") != null)
        }.distinctBy { it.id }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    fun play(auth: HueCredential, spell: String, selected: List<HueLight>, active: () -> Boolean): Boolean {
        val allowed = selected.distinctBy { it.id }
        require(allowed.size in 1..6 && allowed.all { hueLightId.matches(it.id) })
        val scene = RoomScenes.plan(spell, RoomTargets(listOf("light.hue")))
        if (scene.isEmpty()) return false
        for (step in scene) {
            if (!active()) return false
            var remaining = step.waitBeforeMillis
            while (remaining > 0 && active()) {
                val wait = minOf(remaining, 100)
                Thread.sleep(wait)
                remaining -= wait
            }
            for (light in allowed) {
                if (!active()) return false
                val result = transport.request("PUT", "/clip/v2/resource/light/${light.id}", auth.bridgeId,
                    auth.key, hueLightPayload(light, step))
                val records = checkedData(result, auth)
                check((0 until records.length()).any { records.optJSONObject(it)?.optString("rid") == light.id })
                if (allowed.size > 1) Thread.sleep(120)
            }
        }
        return active()
    }

    private fun checkedData(reply: HueReply, auth: HueCredential): JSONArray {
        check(reply.verifiedBridgeId == auth.bridgeId)
        val response = JSONObject(reply.text)
        check(response.getJSONArray("errors").length() == 0)
        return response.getJSONArray("data")
    }
}

internal fun hueLightPayload(light: HueLight, step: RoomStep): JSONObject {
    require(step.service == RoomService.LIGHT_ON || step.service == RoomService.LIGHT_OFF)
    val on = step.service == RoomService.LIGHT_ON
    return JSONObject().put("on", JSONObject().put("on", on)).apply {
        if (on && light.dimming) step.brightness?.let { put("dimming", JSONObject().put("brightness", it)) }
        if (on && light.color) step.color?.let { rgb ->
            fun linear(channel: Int): Double {
                val s = channel / 255.0
                return if (s > 0.04045) ((s + 0.055) / 1.055).pow(2.4) else s / 12.92
            }
            val r = linear(rgb.red); val g = linear(rgb.green); val b = linear(rgb.blue)
            val x = r * .664511 + g * .154324 + b * .162028
            val y = r * .283881 + g * .668433 + b * .047685
            val z = r * .000088 + g * .072310 + b * .986039
            val total = x + y + z
            if (total > 0) put("color", JSONObject().put("xy", JSONObject().put("x", x / total).put("y", y / total)))
        }
        step.transitionSeconds?.let { put("dynamics", JSONObject().put("duration", (it * 1000).toInt())) }
    }
}
