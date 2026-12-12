package com.lamontlabs.recaster

import org.junit.Assert.assertEquals
import org.junit.Test

class PrimaryGripBadgeTest {
    private fun badge(gate: PrimaryGripBadge, ready: Boolean = true, status: String = "Live notifications enabled") =
        WandBadgeState.from(ready, status, gate)

    @Test fun partialTouchRemainsGreenAndFullPrimaryGripShowsBlueLabel() {
        val idle = PrimaryGripBadge.IDLE
        for (mask in 0..14) assertEquals(WandBadgeState.READY, badge(idle.onTouch(true, mask)))
        val held = idle.onTouch(true, 15)
        assertEquals(WandBadgeState.GRIP, badge(held))
        assertEquals("Grip ready", badge(held).label)
    }

    @Test fun genuineReleaseAndFreshGripTransitionIndependently() {
        val held = PrimaryGripBadge.IDLE.onTouch(true, 15)
        val released = held.onTouch(true, 7)
        assertEquals(WandBadgeState.READY, badge(released))
        assertEquals(WandBadgeState.GRIP, badge(released.onTouch(true, 15)))
    }

    @Test fun timeoutOrCompletedOutcomeSuppressesRepeatedHeldNotificationsUntilRelease() {
        var grip = PrimaryGripBadge.IDLE.onTouch(true, 15).finish()
        repeat(7) {
            assertEquals(WandBadgeState.READY, badge(grip))
            grip = grip.onTouch(true, 15)
        }
        assertEquals(WandBadgeState.GRIP, badge(grip.onTouch(true, 0).onTouch(true, 15)))
    }

    @Test fun anOutcomeAfterReleaseDoesNotSuppressTheNextGenuineGrip() {
        val released = PrimaryGripBadge.HELD.onTouch(true, 0)
        assertEquals(WandBadgeState.GRIP, badge(released.finish().onTouch(true, 15)))
    }

    @Test fun notificationsBeforeSetupCannotPromoteOnReadinessAloneOrWithSameHeldMask() {
        val preready = PrimaryGripBadge.IDLE.onTouch(false, 15)
        assertEquals(WandBadgeState.PREPARING, badge(preready,false,"Connected; discovering services"))
        assertEquals(WandBadgeState.READY, badge(preready))
        assertEquals(WandBadgeState.READY, badge(preready.onTouch(true,15)))
        assertEquals(WandBadgeState.GRIP, badge(preready.onTouch(true,3).onTouch(true,15)))
    }

    @Test fun disconnectedAndReconnectingOverrideEvenAStaleHeldBit() {
        assertEquals(WandBadgeState.OFFLINE, badge(PrimaryGripBadge.HELD,false,"Disconnected: 8"))
        assertEquals(WandBadgeState.PREPARING, badge(PrimaryGripBadge.HELD,false,"Disconnected; reconnecting"))
    }

    @Test fun connectedNewSessionDefaultsToGreenRatherThanReusingHistoricalGrip() {
        assertEquals(WandBadgeState.READY, badge(PrimaryGripBadge.IDLE))
        assertEquals(WandBadgeState.READY, WandBadgeState.from(true,"Live notifications enabled"))
    }
}
