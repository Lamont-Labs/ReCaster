package com.lamontlabs.recaster.ble

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BundledEffectAssetTest {
    @Test
    fun bundledCommunityEffectsCompileWithoutSendingHaptics() {
        val asset = File("src/main/assets/effects/eigger-default-effects.json")
        assertTrue("Bundled effects asset is missing", asset.isFile)
        val book = JSONObject(asset.readText())
        val keys = book.keys().asSequence().filter { it.endsWith("|WAND") }.toList()

        assertEquals(60, keys.size)
        assertEquals("MIT", book.getJSONObject("_source").getString("license"))

        keys.forEach { key ->
            val raw = book.getJSONArray(key).getString(0)
            val commands = JSONArray(raw)
            assertTrue("$key has no commands", commands.length() > 0)
            for (index in 0 until commands.length()) {
                assertFalse("$key contains a haptic command", commands.getJSONObject(index).getString("command") == "buzz")
            }
            val compiled = MacroJsonImport.parse(raw, DeviceKind.WAND)
            assertTrue("$key has no light output", compiled.steps.any { it is EffectStep.Light })
            assertTrue("$key unexpectedly includes haptics", compiled.steps.none { it is EffectStep.Buzz })
        }

        assertTrue(File("src/main/assets/effects/LICENSE.txt").readText().contains("MIT License"))
    }
}
