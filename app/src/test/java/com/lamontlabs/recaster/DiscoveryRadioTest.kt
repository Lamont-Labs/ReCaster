package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class DiscoveryRadioTest {
    @Test fun coldBootWithoutAdapterDoesNotSpendTheRestoreOpportunity() {
        val flow=DiscoveryRecovery()
        assertFalse(flow.canAutoDiscover(true,false))
        assertFalse(flow.claimRestore(true,false))
        assertTrue(flow.claimRestore(true,true))
        assertFalse(flow.claimRestore(true,true))
    }
    @Test fun disabledScanRequiresAnotherTapAfterUserTurnsOnBluetooth() {
        val flow=DiscoveryRecovery()
        assertFalse(flow.beginExplicitScan(true,false))
        assertTrue(flow.explicitScanRequired)
        assertFalse(flow.canAutoDiscover(true,true))
        assertFalse(flow.claimRestore(true,true))
        assertTrue(flow.beginExplicitScan(true,true))
        assertTrue(flow.claimRestore(true,true))
        assertFalse(flow.claimRestore(true,true))
    }
    @Test fun rotationInSettingsDoesNotConsentToScan() {
        val old=DiscoveryRecovery()
        assertFalse(old.beginExplicitScan(true,false))
        val recreated=DiscoveryRecovery(old.explicitScanRequired)
        assertFalse(recreated.claimRestore(true,true))
        assertFalse(recreated.beginExplicitScan(false,true))
        assertTrue(recreated.beginExplicitScan(true,true))
        assertTrue(recreated.claimRestore(true,true))
    }
    @Test fun toggleAfterRestoreDoesNotReassignRememberedSlotsAgain() {
        val flow=DiscoveryRecovery()
        assertTrue(flow.claimRestore(true,true))
        assertFalse(flow.beginExplicitScan(true,false))
        assertTrue(flow.beginExplicitScan(true,true))
        assertFalse(flow.claimRestore(true,true))
    }
    @Test fun passiveOffStatusCanLatchBothTurnOnAndRegrant() {
        val flow=DiscoveryRecovery()
        flow.requireExplicitScan()
        assertFalse(flow.canAutoDiscover(false,true))
        assertFalse(flow.canAutoDiscover(true,false))
        assertFalse(flow.canAutoDiscover(true,true))
        assertTrue(flow.beginExplicitScan(true,true))
        assertTrue(flow.canAutoDiscover(true,true))
    }
}
