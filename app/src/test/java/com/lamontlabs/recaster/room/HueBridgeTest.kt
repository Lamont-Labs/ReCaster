package com.lamontlabs.recaster.room

import java.net.Inet4Address
import java.net.InetAddress
import org.junit.Assert.*
import org.junit.Test

class HueBridgeTest {
    private val light = "01234567-aaaa-bbbb-cccc-0123456789ab"
    private val bridgeId = "001788fffe123456"
    private val key = "local-device-key-123456"
    private val auth = HueCredential(bridgeId, "192.168.1.20", key)

    @Test fun onlyPeersOnSamePrivateSubnetAreAllowed() {
        val own = InetAddress.getByName("192.168.1.10") as Inet4Address
        assertEquals("192.168.1.20", hueAddress(auth.address, own, 24).hostAddress)
        for (input in listOf("example.org", "192.168.1.20:443", "10.0.0.8", "8.8.8.8",
            "192.168.1.255", "192.168.1.0", "192.168.1.10", "192.168.1.+4")) {
            assertThrows(IllegalArgumentException::class.java) { hueAddress(input, own, 24) }
        }
    }

    @Test fun bridgeIdentityMustMatchVerifiedCertificate() {
        assertEquals(bridgeId, hueCertificateId("CN=001788FFFE123456,O=Philips Hue"))
        assertNull(hueCertificateId("CN=example.org,O=Hue"))
        assertNull(hueCertificateId("CN=001788fffe123456,CN=001788fffe123456"))
        val bridge = HueBridge { method, path, expected, token, _ ->
            assertEquals("GET", method)
            assertEquals("/api/config", path)
            assertNull(expected)
            assertNull(token)
            HueReply("{\"bridgeid\":\"001788FFFEABCDEF\"}", bridgeId)
        }
        assertThrows(IllegalStateException::class.java) { bridge.identify() }
    }

    @Test fun pairingRequiresRealLinkButtonAndUsesOnlyBridgeIdentity() {
        val bridge = HueBridge { method, path, expected, token, body ->
            assertEquals("POST", method)
            assertEquals("/api", path)
            assertEquals(bridgeId, expected)
            assertNull(token)
            assertEquals("recaster#android", body!!.getString("devicetype"))
            HueReply("""[{"error":{"type":101}}]""", bridgeId)
        }
        assertThrows(HueLinkButtonRequired::class.java) { bridge.pair(bridgeId, auth.address) }
        val paired = HueBridge { _, _, _, _, _ ->
            HueReply("""[{"success":{"username":"$key"}}]""", bridgeId)
        }.pair(bridgeId, auth.address)
        assertEquals(bridgeId, paired.bridgeId)
        assertEquals(key, paired.key)
    }

    @Test fun onlyLightResourcesAreExposedAndDimmingColorRespectCapabilities() {
        val bridge = HueBridge { method, path, expected, token, _ ->
            assertEquals("GET", method)
            assertEquals("/clip/v2/resource/light", path)
            assertEquals(bridgeId, expected)
            assertEquals(key, token)
            HueReply("""{"errors":[],"data":[
                {"id":"$light","type":"light","metadata":{"name":"Desk"},"on":{"on":true},"dimming":{},"color":{}},
                {"id":"$light","type":"grouped_light","on":{"on":true}},
                {"id":"../api","type":"light","on":{}}
            ]}""", bridgeId)
        }
        val desk = bridge.lights(auth).single()
        assertEquals(HueLight(light, "Desk", true, true), desk)
        val targets = RoomTargets(listOf("light.hue"))
        val lumos = hueLightPayload(desk, RoomScenes.plan("Lumos", targets).single())
        assertTrue(lumos.getJSONObject("on").getBoolean("on"))
        assertEquals(70, lumos.getJSONObject("dimming").getInt("brightness"))
        val color = RoomScenes.plan("Colovaria", targets).single()
        val xy = hueLightPayload(desk, color).getJSONObject("color").getJSONObject("xy")
        assertTrue(xy.getDouble("x") in 0.0..1.0 && xy.getDouble("y") in 0.0..1.0)
        assertFalse(hueLightPayload(desk.copy(color=false), color).has("color"))
        assertFalse(hueLightPayload(desk.copy(dimming=false), RoomScenes.plan("Lumos", targets).single()).has("dimming"))
    }

    @Test fun onlySelectedLightGetsNoxAndNoTrafficAfterCancellationOrUnsupportedSpell() {
        var called = 0
        val bridge = HueBridge { method, path, expected, token, body ->
            called++
            assertEquals("PUT", method)
            assertEquals("/clip/v2/resource/light/$light", path)
            assertEquals(bridgeId, expected)
            assertEquals(key, token)
            assertFalse(body!!.getJSONObject("on").getBoolean("on"))
            assertFalse(body.has("color"))
            HueReply("""{"errors":[],"data":[{"rid":"$light","rtype":"light"}]}""", bridgeId)
        }
        val selected = listOf(HueLight(light, "Desk", true, true))
        assertFalse(bridge.play(auth, "Lumos", selected){false})
        assertFalse(bridge.play(auth, "Finite", selected){true})
        assertTrue(bridge.play(auth, "Nox", selected){true})
        assertEquals(1, called)
    }

    @Test fun hueApiErrorsAndWrongAcknowledgementsAreNotSuccess() {
        val selected = listOf(HueLight(light, "Desk", false, true))
        for (data in listOf("""{"errors":[{"description":"failure"}],"data":[]}""",
            """{"errors":[],"data":[{"rid":"unrelated","rtype":"light"}]}""")) {
            val bridge = HueBridge { _, _, _, _, _ -> HueReply(data, bridgeId) }
            assertThrows(IllegalStateException::class.java) { bridge.play(auth, "Lumos", selected){true} }
        }
    }
}
