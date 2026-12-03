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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (guide.origin == MovementGuideOrigin.LICENSED_DIAGRAM) {
                "Licensed source diagram"
            } else {
                "ReCaster suggestion • unverified"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )

        when (guide.origin) {
            MovementGuideOrigin.LICENSED_DIAGRAM -> LicensedGuideImage(guide)
            MovementGuideOrigin.RECASTER_SUGGESTION -> SuggestedGuideDrawing(guide)
        }

        Text(guide.instruction, style = MaterialTheme.typography.bodyMedium)
        Text(
            if (guide.origin == MovementGuideOrigin.LICENSED_DIAGRAM) {
                "Practice reference only. Local motion matching is optional; spells sent by wand firmware are handled without a template import."
            } else {
                "Original visual suggestion only. It is not a verified source movement and is not used for wand recognition or scored practice."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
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
                .heightIn(max = 280.dp)
                .background(Color.Black)
        )
    }
}

@Composable
private fun SuggestedGuideDrawing(guide: BuiltInMovementGuide) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(Color(0xFF100D19))
            .semantics { contentDescription = guide.instruction }
    ) {
        val points = guide.points
        fun point(index: Int) = androidx.compose.ui.geometry.Offset(
            size.width * (0.5f + points[index].x.toFloat() * 0.46f),
            size.height * (0.5f + points[index].y.toFloat() * 0.46f)
        )

        points.indices.drop(1).forEach { index ->
            drawLine(
                color = Color(0xFFE9C77B),
                start = point(index - 1),
                end = point(index),
                strokeWidth = 4.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        drawCircle(Color(0xFF72B8A4), radius = 7.dp.toPx(), center = point(0))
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
