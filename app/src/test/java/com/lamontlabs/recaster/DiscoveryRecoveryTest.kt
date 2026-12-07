package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class DiscoveryRecoveryTest {
    @Test fun coldLaunchWithPermissionCanRestoreOnce() {
        val flow=DiscoveryRecovery()
        assertTrue(flow.canAutoDiscover(true,true));assertTrue(flow.claimRestore(true,true))
        assertFalse(flow.claimRestore(true,true));assertTrue(flow.canAutoDiscover(true,true))
    }

    @Test fun noPermissionDoesNotConsumeRestoreOpportunity() {
        val flow=DiscoveryRecovery()
        assertFalse(flow.canAutoDiscover(false,true));assertFalse(flow.claimRestore(false,true))
        assertTrue(flow.claimRestore(true,true));assertFalse(flow.claimRestore(true,true))
    }

    @Test fun returningFromSettingsDoesNotScanOrRestoreBeforeATap() {
        val flow=DiscoveryRecovery()
        flow.requireExplicitScan()
        assertFalse(flow.canAutoDiscover(true,true));assertFalse(flow.claimRestore(true,true))
        assertTrue(flow.beginExplicitScan(true,true))
        assertTrue(flow.claimRestore(true,true));assertTrue(flow.canAutoDiscover(true,true))
    }

    @Test fun recreatedActivityStillHonorsPreviouslyDeniedPermissionGate() {
        val prior=DiscoveryRecovery()
        prior.requireExplicitScan()
        val resumed=DiscoveryRecovery(prior.explicitScanRequired)
        assertTrue(resumed.explicitScanRequired);assertFalse(resumed.claimRestore(true,true))
        assertFalse(resumed.canAutoDiscover(true,true))
        assertTrue(resumed.beginExplicitScan(true,true));assertTrue(resumed.claimRestore(true,true))
    }

    @Test fun explicitPermissionGrantCompletesUserActionAndThenRestores() {
        val flow=DiscoveryRecovery()
        flow.requireExplicitScan()
        assertTrue(flow.beginExplicitScan(true,true));assertFalse(flow.explicitScanRequired)
        assertTrue(flow.claimRestore(true,true));assertFalse(flow.claimRestore(true,true))
    }

    @Test fun revokedPermissionCannotClearManualGate() {
        val flow=DiscoveryRecovery()
        assertFalse(flow.beginExplicitScan(false,true))
        assertTrue(flow.explicitScanRequired);assertFalse(flow.canAutoDiscover(false,true))
        assertFalse(flow.canAutoDiscover(true,true));assertFalse(flow.claimRestore(true,true))
    }

    @Test fun regrantWithinOneTransportLifetimeDoesNotDuplicateRestore() {
        val flow=DiscoveryRecovery()
        assertTrue(flow.claimRestore(true,true))
        flow.requireExplicitScan()
        assertTrue(flow.beginExplicitScan(true,true));assertFalse(flow.claimRestore(true,true))
    }
}
