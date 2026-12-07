package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Source-wiring regression only. This does not run Android permission flows. */
class DiscoveryRecoveryWiringTest {
    private val activity=File("src/main/java/com/lamontlabs/recaster/MainActivity.kt").readText()
    private val start=activity.substringAfter("private fun startUserDiscovery").substringBefore("private val permissionRequest")
    private val callback=activity.substringAfter("private val permissionRequest").substringBefore("private fun openDiscoveryPermissionSettings")
    private val tick=activity.substringAfter("private val discoveryTick").substringBefore("private fun resumeDiscovery")
    private val restore=activity.substringAfter("private fun restoreConnections()").substringBefore("private fun startUserDiscovery")
    private val resume=activity.substringAfter("override fun onResume()").substringBefore("override fun onStop()")
    @Test fun bothExplicitGrantPathsShareTheSameRecovery() {
        assertTrue(callback.contains("startUserDiscovery()"))
        assertTrue(activity.contains("if(transport.hasPermissions()) startUserDiscovery()"))
        assertFalse(start.contains("resumeRemembered"))
        assertTrue(start.contains("restoreConnections()"))
    }
    @Test fun automaticDiscoverTickDoesNotScanAfterPassivePermissionChange() {
        assertTrue(tick.contains("discoveryRecovery.canAutoDiscover(allowed,radio)"))
    }
    @Test fun coldRestoreAndRotatedReturnRespectTheGate() {
        assertTrue(restore.contains("discoveryRecovery.claimRestore(transport.hasPermissions(),transport.discoveryRadioReady())"))
        assertTrue(activity.contains("savedInstanceState?.getBoolean(\"discovery_explicit_scan_required\")"))
        assertTrue(activity.contains("outState.putBoolean(\"discovery_explicit_scan_required\",discoveryRecovery.explicitScanRequired)"))
    }
    @Test fun denialRequiresANewExplicitScanButPassiveResumeOnlyUpdatesCopy() {
        assertTrue(callback.contains("discoveryRecovery.requireExplicitScan()"))
        assertTrue(resume.contains("Permission granted. Tap Scan"))
        assertFalse(resume.contains("restoreConnections("))
        assertFalse(resume.contains("startScan("))
        assertFalse(resume.contains("beginExplicitScan("))
    }
    @Test fun explicitScanUsesActualPermissionNotJustCallbackBooleans() {
        assertTrue(callback.contains("transport.hasPermissions()"))
    }
    @Test fun stopStillDisablesBothBackgroundDiscoverySlots() {
        assertTrue(activity.contains("autoDiscoverPrimary=false;autoDiscoverBox=false;handler.removeCallbacks(discoveryTick);transport.stopScan()"))
    }
}
