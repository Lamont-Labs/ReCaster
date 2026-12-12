package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AtlasScreenWiringTest {
    private fun source(name: String) = File("src/main/java/com/lamontlabs/recaster", name).readText()
    private val activity get() = source("MainActivity.kt")

    @Test fun originalDeviceTabsAreCompleteAndLightingRemainsOptIn() {
        assertEquals(listOf("Wand","Lights","Speakers","TV"),AtlasDeviceTab.entries.map{it.label})
        val lights=activity.substringAfter("AtlasDeviceTab.LIGHTS -> item").substringBefore("AtlasDeviceTab.SPEAKERS -> item")
        assertTrue(lights.contains("Connect Philips Hue")&&lights.contains("Find LIFX color bulbs"))
        val hue=activity.substringAfter("""else if(page=="Hue")""").substringBefore("""else if(page=="LIFX")""")
        assertTrue(hue.contains("if(hueReadyToPair)AlertDialog")&&hue.contains("connectHue(pair=true)"))
        assertTrue(hue.contains("invalidateGateway();stopLifx();hueEnabled=true"))
        assertTrue(hue.contains("Use \${light.name} for spells"))
    }

    @Test fun hostJoinAndTheExistingNetworkRoundUseRealControllerState() {
        assertTrue(activity.contains("duelJoinFirst=false;page=\"Wi-Fi Duel\"")&&
            activity.contains("duelJoinFirst=true;page=\"Wi-Fi Duel\""))
        val wifi=source("WifiDuelScreen.kt")
        assertTrue(wifi.contains("AtlasCountdown(seconds)")&&wifi.contains("SpellGestureMark(spell"))
        assertTrue(wifi.contains("state.scores.winner")&&wifi.contains("controller::rematch"))
    }

    @Test fun successfulCastReceiptRequiresANewWandMatchAndWaitsForVideo() {
        val receipt=activity.substringAfter("castVisualResult?.takeIf{").substringBefore("AtlasCard {")
        assertTrue(receipt.contains("it.revision>seenCast")&&receipt.contains("CastVisualOutcome.MATCHED"))
        assertTrue(receipt.contains("it.spell==entry.name")&&receipt.contains("videoFile==null"))
        assertTrue(receipt.contains("!wifiDuel.underway"))
        assertTrue(activity.contains("PracticeSource.SIMULATED"))
    }
}
