package com.lamontlabs.recaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A ReCaster interpretation of the known original screen language, not an archived layout. */
@Composable
internal fun HomeStudySpread(
    spell: String,
    firstLesson: Boolean,
    ready: Boolean,
    profileLabel: String,
    onStudy: () -> Unit,
    onWand: () -> Unit,
    onProfile: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = 330.dp).clip(shape).background(NightInk)) {
        if (firstLesson) PaintedBackdrop(PaintedScene.WELCOME, Modifier.matchParentSize(), cinematic = true)
        else SpellIllustration(spell, Modifier.matchParentSize(), animate = false, corner = 0.dp, highDefinition = true)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to NightInk.copy(alpha = .20f), .40f to Color.Transparent,
            .70f to NightInk.copy(alpha = .74f), 1f to NightInk
        )))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(if (firstLesson) "YOUR FIRST LESSON" else "CONTINUE YOUR STUDY",
                style = MaterialTheme.typography.labelSmall, color = EmberGold, letterSpacing = 1.8.sp,
                textAlign = TextAlign.Center)
            Text(spell, Modifier.semantics { heading() }, color = Ivory,
                style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Button(onClick = onStudy, modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().padding(top = 6.dp)) {
                Text(if (firstLesson) "Begin the lesson" else "Continue studying")
            }
            TextButton(onClick = onWand, modifier = Modifier.fillMaxWidth()) {
                Text(if (ready) "Cast with your connected wand" else "Connect your wand", textAlign = TextAlign.Center)
            }
            TextButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
                Text(profileLabel, color = Ivory, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun HomeChapterStrip(open: (String) -> Unit) {
    val chapters = listOf(
        Triple("Spellbook", "Spells", PaintedScene.GRIMOIRE),
        Triple("Devices", "Devices", PaintedScene.DEVICES),
        Triple("Duel", "Local Duel", PaintedScene.DUEL)
    )
    @Composable fun tile(title: String, route: String, scene: PaintedScene, modifier: Modifier) {
        Card(onClick = { open(route) }, modifier = modifier.heightIn(min = 94.dp),
            shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = NightInk)) {
            Box(Modifier.fillMaxWidth().heightIn(min = 78.dp)) {
                PaintedBackdrop(scene, Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color.Transparent, 1f to NightInk.copy(alpha = .95f)
                )))
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = 5.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ReCasterIcon(when(route) {
                        "Spells" -> Insignia.GRIMOIRE
                        "Devices" -> Insignia.DEVICES
                        else -> Insignia.DUEL
                    }, Ivory, Modifier.size(27.dp), accent = EmberGold)
                    Text(title, style = MaterialTheme.typography.titleLarge, color = Ivory, textAlign = TextAlign.Center)
                }
            }
        }
    }
    if (LocalDensity.current.fontScale >= 1.35f) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            chapters.forEach { (title, route, scene) -> tile(title, route, scene, Modifier.fillMaxWidth()) }
        }
    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        chapters.forEach { (title, route, scene) -> tile(title, route, scene, Modifier.weight(1f)) }
    }
}

/** Quiet grouping inspired by the original profile's thin horizontal rails. */
@Composable
internal fun ReferencePreferencesGroup(
    title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        HorizontalDivider(color = Ivory.copy(alpha = .16f))
        Text(title, Modifier.semantics { heading() }, color = Ivory, style = MaterialTheme.typography.titleLarge)
        subtitle?.let { Text(it, color = LilacMist, style = MaterialTheme.typography.bodySmall) }
        content()
    }
}
