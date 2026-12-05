package com.lamontlabs.recaster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal enum class SignalMood(val tint: Color) {
    QUIET(LilacMist), READY(Color(0xFF9CE5C3)), ACTION(EmberGold), NOTICE(Color(0xFFFFC29C))
}

@Composable
internal fun SignalPill(label: String, mood: SignalMood, announce: Boolean = false, modifier: Modifier = Modifier) {
    Surface(modifier, shape = CircleShape, color = mood.tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, mood.tint.copy(alpha = 0.32f))) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            .then(if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(mood.tint, CircleShape))
            Text(label, style = MaterialTheme.typography.labelSmall, color = mood.tint)
        }
    }
}

@Composable
internal fun RitualHeading(kicker: String, title: String, detail: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(kicker, color = EmberGold, style = MaterialTheme.typography.labelSmall)
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        if (!detail.isNullOrEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = LilacMist)
    }
}

@Composable
internal fun RitualAction(title: String, detail: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 68.dp).semantics { contentDescription = title },
        colors = CardDefaults.outlinedCardColors(containerColor = Color(0xFF21162A)),
        border = BorderStroke(1.dp, Color(0xFF47344F))) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Ivory)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = LilacMist)
            }
            Canvas(Modifier.size(18.dp)) {
                val start = size.width * .30f
                val end = size.width * .69f
                val h = size.height * .5f
                drawLine(EmberGold, Offset(start, h*.60f), Offset(end,h), 1.5.dp.toPx(), StrokeCap.Round)
                drawLine(EmberGold, Offset(end,h), Offset(start, h*1.40f), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
internal fun BrassMasthead(wandReady: Boolean, onHome: () -> Unit, onProfile: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onHome) { Text("Home") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("RECASTER", style = MaterialTheme.typography.labelMedium, color = EmberGold, textAlign = TextAlign.Center)
                Text(if (wandReady) "Wand connected" else "Wand offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (wandReady) SignalMood.READY.tint else LilacMist, textAlign = TextAlign.Center)
            }
            TextButton(onClick = onProfile) { Text("Wizard") }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(
            Brush.horizontalGradient(listOf(Color.Transparent, EmberGold.copy(alpha = .33f), Color.Transparent))))
    }
}

/** Up follows the visible parent instead of quitting from a detail or tool screen. */
internal fun polishUpDestination(page: String): String? = when (page) {
    "Home" -> null
    "TV", "LIFX", "Lighting" -> "Devices"
    "Wi-Fi Duel", "Practice Duel", "Quick Draw", "Challenge" -> "Local Duel"
    "Achievements", "Settings" -> "Profile"
    "Restore", "Casting" -> "Spells"
    else -> "Home"
}
