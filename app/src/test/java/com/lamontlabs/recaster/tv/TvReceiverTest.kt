package com.lamontlabs.recaster.tv

import java.io.ByteArrayInputStream
import java.net.Inet4Address
import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class TvReceiverTest {
    private val token = "1234567890abcdef1234567890abcdef12345678"
    private val host = "192.168.2.60:19199"
    private val http = TvHttp(token, 19199, "192.168.2.60")

    private fun ask(path: String, extras: String = "", hostHeader: String = host, method: String = "GET"): String {
        val request = "$method $path HTTP/1.1\r\nHost: $hostHeader\r\n$extras\r\n"
        return http.answer(ByteArrayInputStream(request.toByteArray()), TvScene(7, "storm")).decodeToString()
    }

    @Test fun pageContainsOriginalScenesAndNeverExposesSecret() {
        val result = ask("/")
        assertTrue(result.startsWith("HTTP/1.1 200"))
        assertTrue(result.contains("Cache-Control: no-store"))
        assertTrue(result.contains("connect-src 'self'"))
        assertTrue(result.contains("prefers-reduced-motion"))
        for (scene in listOf("fire", "rain", "spirit")) assertTrue(result.contains("id=\"$scene\""))
        assertFalse(result.contains(token))
    }

    @Test fun sceneIsAvailableOnlyWithPrivateKey() {
        assertTrue(ask("/scene").startsWith("HTTP/1.1 401"))
        assertTrue(ask("/scene", "Authorization: Bearer invalid\r\n").startsWith("HTTP/1.1 401"))
        assertTrue(ask("/scene", "Authorization: Bearer $token\r\n").endsWith("""{"id":7,"theme":"storm","animal":""}"""))
        assertTrue(ask("/scene", "Authorization: Bearer $token\r\nSec-Fetch-Site: cross-site\r\n").startsWith("HTTP/1.1 403"))
        assertFalse(ask("/scene?token=$token").contains(token))
    }

    @Test fun wrongHostAndUnboundedOrMalformedInputAreRejected() {
        assertTrue(ask("/", hostHeader = "external.invalid").startsWith("HTTP/1.1 400"))
        assertTrue(ask("/", extras = "X-Long: ${"a".repeat(4100)}\r\n").startsWith("HTTP/1.1 400"))
        assertTrue(ask("/", extras = "Host: $host\r\n").startsWith("HTTP/1.1 400"))
        assertTrue(ask("/", extras = "Content-Length: 3\r\n").startsWith("HTTP/1.1 400"))
        assertTrue(ask("/", method = "HEAD").startsWith("HTTP/1.1 405"))
    }

    @Test fun spellsSelectIndependentScenesAndUserValueIsSanitized() {
        assertEquals("fireplace", tvSceneFor(" Incendio ", "", 1)?.theme)
        assertEquals("storm", tvSceneFor("meteolojinx", "", 2)?.theme)
        assertEquals("Irish Wolfhound", tvSceneFor("Expecto Patronum", " Irish Wolfhound ", 3)?.animal)
        assertEquals("", tvSceneFor("Expecto Patronum", "Stag\"\n</script>", 4)?.animal)
        assertEquals("", safeAnimal("Random"))
        assertNull(tvSceneFor("Lumos", "Stag", 5))
    }

    @Test fun receiverRejectsPublicAndLoopbackBindBeforeOpeningSocket() {
        for (ip in listOf("8.8.8.8", "127.0.0.1", "0.0.0.0")) {
            val addr = InetAddress.getByName(ip) as Inet4Address
            assertThrows(IllegalArgumentException::class.java) { TvReceiver.start(addr, 24) }
        }
    }
}
