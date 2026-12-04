package com.lamontlabs.recaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PolishNavigationTest {
    @Test fun accessoriesReturnToTheDevicesHub() {
        listOf("TV", "LIFX", "Lighting").forEach { assertEquals("Devices", polishUpDestination(it)) }
    }

    @Test fun specialistToolsReturnToTheirParent() {
        listOf("Wi-Fi Duel", "Practice Duel", "Quick Draw", "Challenge").forEach {
            assertEquals("Local Duel", polishUpDestination(it))
        }
        assertEquals("Spells", polishUpDestination("Casting"))
        assertEquals("Spells", polishUpDestination("Restore"))
        assertEquals("Profile", polishUpDestination("Settings"))
    }

    @Test fun baseScreensReturnHomeWithoutTrappingTheUser() {
        assertEquals("Home", polishUpDestination("Devices"))
        assertEquals("Home", polishUpDestination("Spells"))
        assertNull(polishUpDestination("Home"))
    }
}
