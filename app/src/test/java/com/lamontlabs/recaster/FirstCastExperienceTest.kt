package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class FirstCastExperienceTest {
    @Test fun setupSeparatesPermissionBluetoothDiscoveryAndActualReadiness() {
        fun state(permission:Boolean=true, bluetooth:Boolean=true, badge:WandBadgeState=WandBadgeState.OFFLINE,
                  message:String="", connection:String="") =
            FirstCastConnection.from(permission,bluetooth,badge,message,connection)
        assertEquals(FirstCastConnection.PERMISSION, state(permission=false))
        assertEquals(FirstCastConnection.BLUETOOTH, state(bluetooth=false))
        assertEquals(FirstCastConnection.SCANNING, state(message="Scanning for wand and box"))
        assertEquals(FirstCastConnection.NOT_FOUND, state(message="Scan stopped"))
        assertEquals(FirstCastConnection.RETRY, state(message="Scan failed: 2"))
        assertEquals(FirstCastConnection.CONNECTING, state(badge=WandBadgeState.PREPARING, message="Scan stopped"))
        assertEquals(FirstCastConnection.READY, state(badge=WandBadgeState.GRIP))
    }

    @Test fun rehearsalIsABoundedLocalProgressionWithNoHardwareOrTrainingEntryPoint() {
        val first=RehearsalStep.DISCOVER
        assertEquals(RehearsalStep.GRIP, first.next())
        assertEquals(RehearsalStep.CAST, first.next().next())
        assertEquals(RehearsalStep.REVEAL, first.next().next().next())
        assertEquals(RehearsalStep.REVEAL, RehearsalStep.REVEAL.next())
        val demo=File("src/main/java/com/lamontlabs/recaster/FirstCastExperience.kt").readText()
            .substringAfter("internal fun FirstCastRehearsal")
        for (forbidden in listOf("WandProtocol","requestWandScan","castHue","castLifx","gatewayRequest",
                "training.","finishPractice","VirtualWand","playHardware","castTV","AudioTrack"))
            assertFalse("Demo must not use $forbidden", demo.contains(forbidden))
    }

    @Test fun staleProviderResponsesCannotChangeTheNextCast() {
        val pending=CastEffectReceipt(12, "Hue Bridge", EffectSignal.WAITING)
        assertEquals(pending, pending.resolve(11, EffectSignal.ACCEPTED))
        val accepted=pending.resolve(12, EffectSignal.ACCEPTED)
        assertEquals("Hue Bridge acknowledged the command", accepted.label())
        assertEquals(accepted, accepted.resolve(12, EffectSignal.UNCONFIRMED))
        assertEquals("Light response not confirmed", pending.resolve(12, EffectSignal.UNCONFIRMED).label())
        assertEquals("Only some lights acknowledged the command", pending.resolve(12, EffectSignal.PARTIAL).label())
    }
}
