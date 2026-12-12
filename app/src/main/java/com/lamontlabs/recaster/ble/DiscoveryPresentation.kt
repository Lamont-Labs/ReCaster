package com.lamontlabs.recaster.ble

/**
 * Discovery is a separate operation from an established wand connection.
 * The platform transport still emits both kinds of status in one callback.
 */
internal object DiscoveryPresentation {
    fun isDiscoveryEvent(message: String): Boolean =
        message.startsWith("Scan") ||
            message == "Bluetooth permissions required" ||
            message == "Bluetooth unavailable or disabled"

    fun permissionHelp(requestDenied: Boolean, sdk: Int): String? {
        if (!requestDenied) return null
        return if (sdk >= 31) {
            "Allow Nearby devices in Android settings, then return and tap Scan. You can still use simulated practice."
        } else {
            "Allow Location in Android settings for Bluetooth discovery, then return and tap Scan. You can still use simulated practice."
        }
    }
}
