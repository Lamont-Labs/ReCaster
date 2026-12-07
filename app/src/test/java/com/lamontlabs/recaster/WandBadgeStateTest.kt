package com.lamontlabs.recaster

import org.junit.Assert.assertEquals
import org.junit.Test

class WandBadgeStateTest {
    @Test fun notificationReadinessIsAuthoritative() {
        assertEquals(WandBadgeState.READY, WandBadgeState.from(true, "Live notifications enabled"))
        assertEquals(WandBadgeState.READY, WandBadgeState.from(true, "Motion unavailable: negotiated MTU"))
        assertEquals(WandBadgeState.OFFLINE, WandBadgeState.from(false, "Live notifications enabled"))
    }
    @Test fun transportLinkAndServiceDiscoveryArePreparing() {
        for (status in listOf("Connecting to Fictional", "Connected; discovering services", "Discovered 4 services", "Disconnected; reconnecting"))
            assertEquals(WandBadgeState.PREPARING, WandBadgeState.from(false, status))
    }
    @Test fun plainDisconnectFailureAndScannerAreNotReady() {
        for (status in listOf("Disconnected: 8", "Connection setup timed out", "Notification subscription failed: 0",
            "Scanning for wand and box", "Simulator connected", "Connection rejected", ""))
            assertEquals(WandBadgeState.OFFLINE, WandBadgeState.from(false, status))
    }
    @Test fun pairingNamesAndDriverErrorsAreNotRendered() {
        assertEquals("Preparing wand", WandBadgeState.from(false, "Connecting to EXAMPLE_TEST_NAME").label)
        assertEquals("Wand not connected", WandBadgeState.from(false, "Connection failed: EXAMPLE_TEST_DETAIL").label)
    }
}
