package com.lamontlabs.recaster

/** A denied or interrupted permission request is resumed by the user's Scan action. */
internal class DiscoveryRecovery(requiresScanOnReturn: Boolean = false) {
    var explicitScanRequired = requiresScanOnReturn
        private set
    private var rememberedSlotsRestored = false

    fun requireExplicitScan() { explicitScanRequired = true }

    fun canAutoDiscover(hasPermission: Boolean, radioReady: Boolean) = hasPermission && radioReady && !explicitScanRequired

    fun beginExplicitScan(hasPermission: Boolean, radioReady: Boolean): Boolean {
        if (!hasPermission || !radioReady) {
            requireExplicitScan()
            return false
        }
        explicitScanRequired = false
        return true
    }

    /** Claim once per transport lifetime, not once per permission prompt. */
    fun claimRestore(hasPermission: Boolean, radioReady: Boolean): Boolean {
        if (!canAutoDiscover(hasPermission, radioReady) || rememberedSlotsRestored) return false
        rememberedSlotsRestored = true
        return true
    }
}
