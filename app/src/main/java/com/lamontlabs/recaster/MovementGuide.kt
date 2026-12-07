package com.lamontlabs.recaster

import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.BuiltInMovementGuide
import com.lamontlabs.recaster.spell.MovementGuideCatalog
import com.lamontlabs.recaster.spell.MovementGuideOrigin

private val GuideGold = Color(0xFFE9C77B)
private val GuideIvory = Color(0xFFF4EADB)
private val GuideMuted = Color(0xFFCDBBD9)
private val GuideBorder = Color(0xFF654F64)
private val GuideShape = RoundedCornerShape(12.dp)

@Composable
fun MovementGuidePanel(spellName: String) {
    val guide = remember(spellName) { MovementGuideCatalog.forSpell(spellName) }
    if (guide == null) {
        Text("Movement guide unavailable.")
        return
    }
    var showDetails by remember(spellName) { mutableStateOf(false) }
    val isSuggestion = guide.origin == MovementGuideOrigin.RECASTER_SUGGESTION

    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, GuideBorder, GuideShape),
        shape = GuideShape,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF211925))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF2B2030), Color(0xFF1A1420))))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "MOVEMENT STUDY",
                style = MaterialTheme.typography.labelSmall,
                color = GuideGold,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
            Text(
                "Follow the wand path",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                color = GuideIvory
            )

            when (guide.origin) {
                MovementGuideOrigin.LICENSED_DIAGRAM -> LicensedGuideImage(guide)
                MovementGuideOrigin.RECASTER_SUGGESTION -> SuggestedGuideDrawing(guide)
            }

            Text(guide.instruction, style = MaterialTheme.typography.bodyLarge, color = GuideIvory)
            Text(
                if (isSuggestion) {
                    "Unverified practice suggestion • not a recognition template"
                } else {
                    "Licensed gesture reference • wand-native casting needs no import"
                },
                style = MaterialTheme.typography.labelMedium,
                color = GuideMuted
            )
            TextButton(onClick = { showDetails = true }, modifier = Modifier.align(Alignment.End)) {
                Text(if (isSuggestion) "About this guide" else "Source", color = GuideGold)
            }
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(if (isSuggestion) "About this movement" else "Movement source") },
            text = {
                Text(
                    if (isSuggestion) {
                        "This is an original visual suggestion, not a verified source movement. It is not used for wand recognition or scored practice."
                    } else {
                        "This MIT-licensed diagram is a visual practice reference. Wand-native spell recognition works without importing a motion template."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showDetails = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun LicensedGuideImage(guide: BuiltInMovementGuide) {
    val context = LocalContext.current
    val asset = requireNotNull(guide.imageAsset)
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open("movement-guides/$asset").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }

    if (bitmap == null) {
        Text("Could not load the bundled movement diagram for ${guide.spellName}.")
    } else {
        DiagramPlate(Modifier.fillMaxWidth().heightIn(min = 184.dp, max = 248.dp)) {
            Image(
                bitmap = bitmap,
                contentDescription = "${guide.spellName} movement diagram",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().heightIn(min = 184.dp, max = 248.dp).padding(11.dp)
            )
        }
    }
}

/** A crisp, static study plate; markings never animate or compete with the movement path. */
@Composable
private fun DiagramPlate(modifier: Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF16101C), Color(0xFF0C0911))))
            .border(1.dp, GuideBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val inset = 7.dp.toPx()
            val rise = 12.dp.toPx()
            val ink = GuideGold.copy(alpha = .62f)
            for (x in listOf(inset, size.width - inset)) for (y in listOf(inset, size.height - inset)) {
                val dx = if (x == inset) rise else -rise
                val dy = if (y == inset) rise else -rise
                drawLine(ink, Offset(x, y), Offset(x + dx, y), .8.dp.toPx())
                drawLine(ink, Offset(x, y), Offset(x, y + dy), .8.dp.toPx())
            }
        }
        content()
    }
}

@Composable
private fun SuggestedGuideDrawing(guide: BuiltInMovementGuide) {
    DiagramPlate(Modifier.fillMaxWidth().height(204.dp)) {
        Canvas(Modifier.fillMaxWidth().height(204.dp).semantics { contentDescription = guide.instruction }) {
            val scale = size.minDimension * .43f
            for (x in -2..2) for (y in -2..2) {
                drawCircle(GuideMuted.copy(alpha = .20f), radius = .9.dp.toPx(),
                    center = center + Offset(x * scale / 3f, y * scale / 3f))
            }
            val points = guide.points
            fun point(index: Int) = center + Offset(
                points[index].x.toFloat() * scale,
                points[index].y.toFloat() * scale
            )

            for (i in 1 until points.size) {
                val from = point(i - 1)
                val to = point(i)
                drawLine(GuideGold.copy(alpha = .22f), from, to, 6.dp.toPx(), StrokeCap.Round)
                drawLine(GuideGold, from, to, 2.8.dp.toPx(), StrokeCap.Round)
            }
            drawCircle(GuideIvory, radius = 4.5.dp.toPx(), center = point(0))
            drawCircle(GuideIvory, radius = 6.dp.toPx(), center = point(points.lastIndex),
                style = Stroke(1.7.dp.toPx()))
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("●  Start", color = GuideIvory, style = MaterialTheme.typography.labelMedium)
        Text("○  Finish", color = GuideIvory, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun MovementGuideLicenseDetails() {
    val context = LocalContext.current
    var showLicense by remember { mutableStateOf(false) }

    Text("53 movement diagrams by eigger • MIT License")
    TextButton(onClick = { showLicense = true }) {
        Text("View diagram license")
    }

    if (showLicense) {
        val license = remember {
            runCatching {
                context.assets.open("movement-guides/LICENSE.txt")
                    .bufferedReader()
                    .use { it.readText() }
            }.getOrElse { "Could not load the bundled MIT license text." }
        }
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("Movement diagram license") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Source: eigger/hass-magic-caster-wand")
                    Text(license)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLicense = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(MovementGuideCatalog.licenseUrl)))
                        }
                    }
                ) { Text("Open source") }
            }
        )
    }
}
