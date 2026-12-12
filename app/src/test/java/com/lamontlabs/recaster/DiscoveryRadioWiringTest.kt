package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Verify actual adapter and Activity entrypoints, not Android system behavior. */
class DiscoveryRadioWiringTest {
    private val source = "src/main/java/com/lamontlabs/recaster/"
    private val activity = File(source+"MainActivity.kt").readText()
    private val transport = File(source+"ble/AndroidBleTransport.kt").readText()
    private val explicit = activity.substringAfter("private fun startUserDiscovery").substringBefore("private val permissionRequest")
    private val restore = activity.substringAfter("private fun restoreConnections").substringBefore("private fun startUserDiscovery")
    private val tick=activity.substringAfter("private val discoveryTick").substringBefore("private fun resumeDiscovery")
    private val settings=activity.substringAfter("private fun openDiscoveryBluetoothSettings").substringBefore("override fun onCreate")
    private val resume=activity.substringAfter("override fun onResume").substringBefore("override fun onStop")
    @Test fun adapterReadIsPermissionGuardedAndSafe() {
        val check=transport.substringAfter("fun discoveryRadioReady").substringBefore("private val stopTask")
        assertTrue(check.contains("hasPermissions()") && check.contains("adapter?.bluetoothLeScanner") &&
            check.contains("SecurityException"))
    }
    @Test fun disabledRadioDoesNotConsumeOneTimeRestore() {
        assertTrue(restore.contains("claimRestore(transport.hasPermissions(),transport.discoveryRadioReady())"))
    }
    @Test fun scanChecksAdapterBeforeConnectingOrScanning() {
        val gate=explicit.indexOf("beginExplicitScan(transport.hasPermissions(),radio)")
        val restore=explicit.indexOf("restoreConnections()")
        val scan=explicit.indexOf("transport.startScan()")
        assertTrue(gate>=0 && restore>gate && scan>restore)
        assertTrue(explicit.substring(gate,restore).contains("return"))
    }
    @Test fun tickNeverCallsScanWhileAdapterIsUnavailable() {
        assertTrue(tick.contains("canAutoDiscover(allowed,radio)") && tick.contains("markDiscoveryBluetoothBlocked()"))
    }
    @Test fun radioSettingsAreUserInitiatedAndReturnIsReadOnly() {
        assertTrue(settings.contains("Settings.ACTION_BLUETOOTH_SETTINGS") && settings.contains("startActivity("))
        assertTrue(activity.contains("onClick={openDiscoveryBluetoothSettings()}"))
        assertTrue(resume.contains("discoveryRadioReady()"))
        assertFalse(resume.contains("restoreConnections(") || resume.contains("startUserDiscovery(") || resume.contains("startScan("))
    }
    @Test fun noNewPermissionOrSystemRadioToggle() {
        assertFalse(transport.contains("adapter?.enable(") || activity.contains("ACTION_REQUEST_ENABLE"))
    }
}
