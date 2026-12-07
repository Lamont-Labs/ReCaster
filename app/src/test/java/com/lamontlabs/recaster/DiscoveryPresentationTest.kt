package com.lamontlabs.recaster

import com.lamontlabs.recaster.ble.DiscoveryPresentation
import org.junit.Assert.*
import org.junit.Test

class DiscoveryPresentationTest {
    @Test fun scanMessagesAreNotConnectionMessages() {
        for (event in listOf(
            "Scanning for wand and box", "Scan stopped", "Scan failed: 2",
            "Scan unavailable: IllegalStateException", "Bluetooth permissions required",
            "Bluetooth unavailable or disabled",
        )) assertTrue(event, DiscoveryPresentation.isDiscoveryEvent(event))
    }

    @Test fun readyAndDisconnectStayWithWandConnection() {
        for (event in listOf(
            "Connected; discovering services", "Live notifications enabled",
            "Disconnected: 8", "Connection unavailable", "BLE command rejected",
            "Motion interrupted",
        )) assertFalse(event, DiscoveryPresentation.isDiscoveryEvent(event))
    }

    @Test fun modernAndroidExplainsNearbyDevicesAndOfflineFallback() {
        val text = DiscoveryPresentation.permissionHelp(true, 35)!!
        assertTrue(text.contains("Nearby devices"))
        assertTrue(text.contains("tap Scan"))
        assertTrue(text.contains("simulated practice"))
        assertFalse(text.contains("Location"))
    }

    @Test fun olderAndroidExplainsLocationWithoutBlockingPractice() {
        val text = DiscoveryPresentation.permissionHelp(true, 30)!!
        assertTrue(text.contains("Location"))
        assertTrue(text.contains("simulated practice"))
        assertFalse(text.contains("Nearby devices"))
    }

    @Test fun noDenialShowsNoPermissionWarning() {
        assertNull(DiscoveryPresentation.permissionHelp(false, 30))
        assertNull(DiscoveryPresentation.permissionHelp(false, 35))
    }
}
