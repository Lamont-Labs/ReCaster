package com.lamontlabs.recaster

/** Display-only summary of the primary wand. GATT link alone is not readiness. */
internal enum class WandBadgeState(val label: String) {
    GRIP("Grip ready"),
    READY("Wand connected"),
    PREPARING("Preparing wand"),
    OFFLINE("Wand not connected");

    companion object {
        fun from(ready: Boolean, transportStatus: String, grip: PrimaryGripBadge = PrimaryGripBadge.IDLE): WandBadgeState = when {
            ready && grip == PrimaryGripBadge.HELD -> GRIP
            ready -> READY
            transportStatus.startsWith("Connecting to ") ||
                transportStatus == "Connected; discovering services" ||
                transportStatus.startsWith("Discovered ") && transportStatus.endsWith(" services") ||
                transportStatus == "Disconnected; reconnecting" -> PREPARING
            else -> OFFLINE
        }
    }
}


// Each display signal is bounded to observed primary touch, never simulation or a prior link.
internal enum class PrimaryGripBadge {
    IDLE, HELD, WAIT_FOR_RELEASE;

    fun onTouch(ready: Boolean, mask: Int): PrimaryGripBadge = when {
        mask != 15 -> IDLE
        !ready || this == WAIT_FOR_RELEASE -> WAIT_FOR_RELEASE
        else -> HELD
    }

    fun finish(): PrimaryGripBadge = if (this == HELD) WAIT_FOR_RELEASE else this
}
