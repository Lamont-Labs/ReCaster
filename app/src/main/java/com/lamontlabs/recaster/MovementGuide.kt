package com.lamontlabs.recaster

import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.BuiltInMovementGuide
import com.lamontlabs.recaster.spell.MovementGuideCatalog
import com.lamontlabs.recaster.spell.MovementGuideOrigin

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
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF554267), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1726))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "MOVEMENT STUDY",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFBDA5D4),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Follow the wand path", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = { showDetails = true }) {
                    Text(if (isSuggestion) "About this guide" else "Source")
                }
            }

            when (guide.origin) {
                MovementGuideOrigin.LICENSED_DIAGRAM -> LicensedGuideImage(guide)
                MovementGuideOrigin.RECASTER_SUGGESTION -> SuggestedGuideDrawing(guide)
            }

            Text(
                guide.instruction,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFF1E8D8)
            )
            Text(
                if (isSuggestion) {
                    "Unverified practice suggestion • not a recognition template"
                } else {
                    "Licensed gesture reference • wand-native casting needs no import"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFC7B6D8)
            )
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
        Image(
            bitmap = bitmap,
            contentDescription = "${guide.spellName} movement diagram",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 184.dp, max = 248.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF564363), RoundedCornerShape(16.dp))
                .background(Color(0xFF09070D))
        )
    }
}

@Composable
private fun SuggestedGuideDrawing(guide: BuiltInMovementGuide) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(204.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF21172D), Color(0xFF0C0A12), Color(0xFF15101D))
                )
            )
            .border(1.dp, Color(0xFF715987), RoundedCornerShape(16.dp))
            .semantics { contentDescription = guide.instruction }
    ) {
        for (x in 1..5) {
            for (y in 1..3) {
                drawCircle(
                    Color(0xFFBDA5D4).copy(alpha = 0.09f),
                    radius = 1.1.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(size.width * x / 6f, size.height * y / 4f)
                )
            }
        }
        val points = guide.points
        fun point(index: Int) = androidx.compose.ui.geometry.Offset(
            size.width * (0.5f + points[index].x.toFloat() * 0.46f),
            size.height * (0.5f + points[index].y.toFloat() * 0.46f)
        )

        points.indices.drop(1).forEach { index ->
            drawLine(
                color = Color(0xFFE9C77B).copy(alpha = 0.2f),
                start = point(index - 1),
                end = point(index),
                strokeWidth = 11.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFE9C77B),
                start = point(index - 1),
                end = point(index),
                strokeWidth = 3.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        drawCircle(Color(0xFF72B8A4).copy(alpha = 0.25f), radius = 15.dp.toPx(), center = point(0))
        drawCircle(Color(0xFF72B8A4), radius = 7.dp.toPx(), center = point(0))
        drawCircle(Color(0xFFD96577).copy(alpha = 0.25f), radius = 15.dp.toPx(), center = point(points.lastIndex))
        drawCircle(Color(0xFFD96577), radius = 7.dp.toPx(), center = point(points.lastIndex))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Start", color = Color(0xFF72B8A4), style = MaterialTheme.typography.labelSmall)
        Text("Finish", color = Color(0xFFD96577), style = MaterialTheme.typography.labelSmall)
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
