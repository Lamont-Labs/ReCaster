package com.lamontlabs.recaster

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class FirstCastConnection {
    PERMISSION, BLUETOOTH, READY, CONNECTING, SCANNING, NOT_FOUND, RETRY, START;

    companion object {
        fun from(permission: Boolean, bluetooth: Boolean, badge: WandBadgeState, scan: String, connection: String) = when {
            !permission -> PERMISSION
            !bluetooth -> BLUETOOTH
            badge == WandBadgeState.GRIP || badge == WandBadgeState.READY -> READY
            badge == WandBadgeState.PREPARING -> CONNECTING
            scan.startsWith("Scanning") -> SCANNING
            scan.startsWith("Scan failed") || scan.startsWith("Scan unavailable") ||
                connection.startsWith("Connection failed") || connection == "Connection rejected" ||
                connection == "Connection unavailable" || connection.startsWith("Disconnected") -> RETRY
            scan == "Scan stopped" -> NOT_FOUND
            else -> START
        }
    }
}

internal enum class RehearsalStep {
    DISCOVER, GRIP, CAST, REVEAL;
    fun next() = entries.getOrElse(ordinal + 1) { REVEAL }
}

internal enum class EffectSignal {
    NOT_ARMED, NOT_MAPPED, WAITING, ACCEPTED, PARTIAL, UNCONFIRMED, PAUSED, BUSY
}
internal data class CastEffectReceipt(
    val revision: Long,
    val provider: String?,
    val signal: EffectSignal
) {
    fun resolve(id: Long, outcome: EffectSignal) =
        if (revision == id && signal == EffectSignal.WAITING) copy(signal = outcome) else this
    fun label(): String = when (signal) {
        EffectSignal.NOT_ARMED -> "Room lights not enabled"
        EffectSignal.NOT_MAPPED -> "No room-light effect for this spell"
        EffectSignal.WAITING -> "Waiting for ${provider ?: "the lighting system"}"
        EffectSignal.ACCEPTED -> "${provider ?: "Lighting system"} acknowledged the command"
        EffectSignal.PARTIAL -> "Only some lights acknowledged the command"
        EffectSignal.UNCONFIRMED -> "Light response not confirmed"
        EffectSignal.PAUSED -> "Room lights paused during Wi-Fi duels"
        EffectSignal.BUSY -> "Room lights busy. Try another cast when ready."
    }
}

@Composable
internal fun CastEffectPanel(result: CastVisualResult?, receipt: CastEffectReceipt?) {
    val current = receipt?.takeIf { result != null && it.revision == result.revision } ?: return
    val spell = result?.spell ?: return
    AtlasCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text("$spell recognized", style = MaterialTheme.typography.titleMedium, color = Ivory)
        Text(current.label(), color = if (current.signal == EffectSignal.ACCEPTED) Color(0xFFACE8D1) else LilacMist)
        if (current.signal == EffectSignal.ACCEPTED)
            Text("Check the room to confirm the light changed.", style = MaterialTheme.typography.bodySmall, color = LilacMist)
    }
}

@Composable
internal fun FirstCastExperience(
    modifier: Modifier, connection: FirstCastConnection, gripReady: Boolean, pending: Boolean,
    result: CastVisualResult?, receipt: CastEffectReceipt?, denied: Boolean,
    onScan: () -> Unit, onBluetooth: () -> Unit, onPermissions: () -> Unit,
    onRehearse: () -> Unit, onReset: () -> Unit, onSpellbook: () -> Unit
) {
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PaintedTitle(PaintedScene.SHOP_DETAIL, "WAND CEREMONY", "First Cast", height = 165.dp)
        }
        item {
            AtlasCard {
                Text("1  Find your wand", Modifier.semantics { heading() }, color = Ivory, style = MaterialTheme.typography.headlineSmall)
                Text(when(connection) {
                    FirstCastConnection.PERMISSION -> "Bluetooth permission is needed to find your wand."
                    FirstCastConnection.BLUETOOTH -> "Bluetooth is off. Turn it on, then scan again."
                    FirstCastConnection.READY -> "Wand ready"
                    FirstCastConnection.CONNECTING -> "Wand found. Waiting for it to be ready."
                    FirstCastConnection.SCANNING -> "Looking for your wand…"
                    FirstCastConnection.NOT_FOUND -> "No wand found. Pick it up to wake it; charge it in the box if it stays dark."
                    FirstCastConnection.RETRY -> "Couldn’t finish connecting. Keep the wand nearby and scan again."
                    FirstCastConnection.START -> "Wake the wand by picking it up, then scan. The presentation box is optional."
                }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = LilacMist)
                when(connection) {
                    FirstCastConnection.READY, FirstCastConnection.SCANNING, FirstCastConnection.CONNECTING -> Unit
                    FirstCastConnection.BLUETOOTH -> AtlasPrimary("Open Bluetooth settings", onBluetooth, modifier = Modifier.fillMaxWidth())
                    FirstCastConnection.PERMISSION -> AtlasPrimary(
                        if (denied) "Open app permissions" else "Allow Bluetooth access",
                        if (denied) onPermissions else onScan, modifier = Modifier.fillMaxWidth())
                    else -> AtlasPrimary("Scan for wand", onScan, modifier = Modifier.fillMaxWidth())
                }
                if (connection != FirstCastConnection.READY)
                    OutlinedButton(onClick = onRehearse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Rehearse without a wand") }
            }
        }
        item {
            AtlasCard {
                Text("2  Cast Lumos", Modifier.semantics { heading() }, color = Ivory, style = MaterialTheme.typography.headlineSmall)
                Text("Hold the wand between thumb and index finger. When the grip is ready, draw the guide’s shape, then lift your thumb.")
                Text(when {
                    connection != FirstCastConnection.READY -> "You can study the movement while you wait."
                    pending -> "Reading your cast…"
                    gripReady -> "Grip ready. Draw Lumos."
                    result?.outcome == CastVisualOutcome.UNMATCHED -> "No spell recognized. Hold steady and try again."
                    result?.outcome == CastVisualOutcome.INCOMPLETE -> "Cast interrupted. Release and try a complete movement."
                    result?.outcome == CastVisualOutcome.MATCHED && !result.spell.equals("Lumos", true) -> "Try Lumos next."
                    result?.spell.equals("Lumos", true) -> "First cast complete."
                    else -> "Waiting for your grip"
                }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = LilacMist)
                if (result?.spell.equals("Lumos", true)) {
                    AtlasPrimary("Open Lumos in the Spellbook", onSpellbook, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = onReset) { Text("Try First Cast again") }
                }
            }
        }
        if (connection == FirstCastConnection.READY) item { CastEffectPanel(result, receipt) }
        item { MovementGuidePanel("Lumos") }
        if (connection == FirstCastConnection.READY) item {
            OutlinedButton(onClick = onRehearse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Rehearse without a wand") }
        }
    }
}

/** Demo state is local to this screen. No transport, providers, or practice stores are reachable here. */
@Composable
internal fun FirstCastRehearsal(modifier: Modifier, onExit: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(RehearsalStep.DISCOVER) }
    val list = rememberLazyListState()
    LaunchedEffect(step) { if (step == RehearsalStep.DISCOVER) list.scrollToItem(0) }
    LazyColumn(modifier.fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PaintedTitle(PaintedScene.SHOP, "DEMO · NO WAND NEEDED", "First Cast rehearsal", height = 162.dp) }
        item {
            AtlasCard {
                Text("Demo only", color = EmberGold, style = MaterialTheme.typography.titleMedium)
                Text("No devices are controlled and no mastery is recorded.")
                Text(when (step) {
                    RehearsalStep.DISCOVER -> "1  Find the wand"
                    RehearsalStep.GRIP -> "2  Hold the grip"
                    RehearsalStep.CAST -> "3  Draw and release"
                    RehearsalStep.REVEAL -> "Demo Lumos complete"
                }, Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, color = Ivory,
                    style = MaterialTheme.typography.headlineSmall)
                Text(when (step) {
                    RehearsalStep.DISCOVER -> "On the day, pick up the wand to wake it. Here, you can simulate finding it."
                    RehearsalStep.GRIP -> "On the real wand, wait for Grip ready. This step only previews that cue."
                    RehearsalStep.CAST -> "Study the shape below, then tap to preview a recognized cast."
                    RehearsalStep.REVEAL -> "Lumos recognized in the demo. The light below is on-screen only."
                })
                if (step != RehearsalStep.REVEAL) AtlasPrimary(when (step) {
                    RehearsalStep.DISCOVER -> "Simulate finding the wand"
                    RehearsalStep.GRIP -> "Simulate grip ready"
                    else -> "Preview Lumos cast"
                }, { step = step.next() }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (step == RehearsalStep.CAST) item { MovementGuidePanel("Lumos") }
        if (step == RehearsalStep.REVEAL) item {
            Box(Modifier.fillMaxWidth().height(207.dp), contentAlignment = Alignment.Center) {
                SpellIllustration("Lumos", Modifier.matchParentSize(), animate = false, highDefinition = true)
            }
        }
        item {
            if (step == RehearsalStep.REVEAL) TextButton(onClick = { step = RehearsalStep.DISCOVER }) { Text("Replay demo") }
            OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Back to First Cast") }
        }
    }
}
