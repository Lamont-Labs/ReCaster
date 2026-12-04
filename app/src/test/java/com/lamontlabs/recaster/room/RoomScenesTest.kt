package com.lamontlabs.recaster.room

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomScenesTest {
    private val targets = RoomTargets(listOf("light.office", "light.room_group", "light.office"), listOf("switch.table_lamp"))

    @Test fun powerUsesExplicitLightsAndDifferentBrightness() {
        val glow = RoomScenes.plan(" LUMOS ", targets).single()
        assertEquals(RoomService.LIGHT_ON, glow.service)
        assertEquals(70, glow.brightness)
        assertEquals(listOf("light.office", "light.room_group"), glow.entities)
        assertEquals(100, RoomScenes.plan("Lumos Maxima", targets).single().brightness)
        assertEquals(RoomService.LIGHT_OFF, RoomScenes.plan("Nox", targets).single().service)
    }

    @Test fun paletteMatchesDocumentedColorIntent() {
        val selected = RoomRgb(20, 80, 170)
        assertEquals(selected, RoomScenes.plan("Colovaria", targets, selected).single().color)
        assertEquals(RoomRgb(255, 255, 255), RoomScenes.plan("Scourgify", targets).single().color)
        val red = requireNotNull(RoomScenes.plan("Ventus", targets).single().color)
        assertTrue(red.red > red.blue && red.red > red.green)
        val steps = RoomScenes.plan("Orchideous", targets)
        assertEquals(3, steps.map { it.color }.distinct().size)
        assertTrue(steps.all { it.service == RoomService.LIGHT_ON })
        assertTrue(steps.drop(1).all { it.waitBeforeMillis >= 1_000 })
    }

    @Test fun plugOnlyActionsRequireOptInAndNeverTouchLights() {
        assertTrue(RoomScenes.plan("Locomotor", targets).isEmpty())
        assertTrue(RoomScenes.plan("Finite", targets).isEmpty())
        val explicit = RoomTargets(targets.lights, targets.lightingPlugs, allowLightingPlugs = true)
        assertEquals(listOf("switch.table_lamp"), RoomScenes.plan("Locomotor", explicit).single().entities)
        assertEquals(RoomService.PLUG_ON, RoomScenes.plan("Locomotor", explicit).single().service)
        assertEquals(RoomService.PLUG_OFF, RoomScenes.plan("Finite", explicit).single().service)
        assertTrue(RoomScenes.plan("Piertotum Locomotor", explicit).isEmpty())
    }

    @Test fun failClosedForUnconfiguredOrBroadAndForeignTargets() {
        assertTrue(RoomScenes.plan("Lumos", RoomTargets()).isEmpty())
        assertThrows(IllegalArgumentException::class.java) { RoomTargets(listOf("all")) }
        assertThrows(IllegalArgumentException::class.java) { RoomTargets(listOf("light.all")) }
        assertThrows(IllegalArgumentException::class.java) { RoomTargets(listOf("switch.plug")) }
        assertThrows(IllegalArgumentException::class.java) { RoomTargets(lightingPlugs = listOf("switch.all")) }
        assertThrows(IllegalArgumentException::class.java) { RoomTargets(lightingPlugs = listOf("lock.door")) }
        assertThrows(IllegalArgumentException::class.java) { HomeAssistantRoomBridge("http://localhost:8123") }
        assertThrows(IllegalArgumentException::class.java) { HomeAssistantRoomBridge("https://example.org/api") }
    }

    @Test fun sceneCancellationDuringDelayPreventsLaterCalls() {
        var sends = 0
        var waited = 0L
        val result = playRoomSteps(RoomScenes.plan("Orchideous", targets), { waited < 150 }, { waited += it }) {
            sends++
            true
        }
        assertEquals(1, sends)
        assertEquals(RoomPlayback.CANCELLED, result)
    }

    @Test fun rejectsFirstFailedCallAndStopsCleanly() {
        var sends = 0
        val result = playRoomSteps(RoomScenes.plan("Orchideous", targets), { true }, {}) {
            sends++
            false
        }
        assertEquals(1, sends)
        assertEquals(RoomPlayback.GATEWAY_REJECTED, result)
        assertEquals(RoomPlayback.NOTHING_TO_SEND, playRoomSteps(emptyList(), { true }, {}, { error("No call") }))
    }

    @Test fun payloadUsesExplicitArrayAndTypedActionData() {
        val lit = RoomScenes.plan("Ventus", targets).single().homeAssistantPayload()
        assertEquals("light.office", lit.getJSONArray("entity_id").getString(0))
        assertEquals("light.room_group", lit.getJSONArray("entity_id").getString(1))
        assertEquals(255, lit.getJSONArray("rgb_color").getInt(0))
        assertEquals(0.6, lit.getDouble("transition"), 0.001)
        val off = RoomScenes.plan("Nox", targets).single().homeAssistantPayload()
        assertEquals(1, off.length())
    }
}
