package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

internal val FolioInk = Color(0xFF101726)
internal val FolioSilver = Color(0xFFCBDAEE)
internal val FolioIvory = Color(0xFFF6F0E2)
internal val FolioOchre = Color(0xFFD9C69F)

internal fun spellFolioPlate(name: String): Pair<Int, String>? = when {
    name.equals("Lumos", ignoreCase = true) -> R.drawable.folio_lumos to "Illumination"
    name.equals("Nox", ignoreCase = true) -> R.drawable.folio_nox to "Extinguishing"
    else -> null
}

@Composable
internal fun SpellFolioArt(name: String, modifier: Modifier, highDefinition: Boolean = false) {
    SpellIllustration(name, modifier, animate = false, corner = 0.dp, highDefinition = highDefinition)
}

@Composable
internal fun SpellFolioEngraving(name: String, modifier: Modifier = Modifier) {
    val plate = spellFolioPlate(name) ?: return
    val shape = RoundedCornerShape(2.dp)
    Image(painterResource(plate.first), contentDescription = null,
        modifier = modifier.clip(shape).border(.7.dp, FolioOchre.copy(alpha = .58f), shape),
        contentScale = ContentScale.Crop)
}

/** Small engraved corners and center tool mark; drawn without adding hit targets. */
@Composable
internal fun FolioTooling(modifier: Modifier, accent: Color = FolioSilver) {
    Canvas(modifier) {
        val inset = 7.dp.toPx()
        val rail = 13.dp.toPx().coerceAtMost(size.minDimension * .18f)
        if (size.minDimension < inset * 3) return@Canvas
        val thin = .7.dp.toPx()
        val line = accent.copy(alpha = .55f)
        for ((x,sx) in listOf(inset to 1f, size.width - inset to -1f)) {
            for ((y,sy) in listOf(inset to 1f, size.height - inset to -1f)) {
                drawLine(line, Offset(x, y + rail * sy), Offset(x, y), thin)
                drawLine(line, Offset(x, y), Offset(x + rail * sx, y), thin)
                drawCircle(line, thin * 1.3f, Offset(x + inset / 2 * sx, y + inset / 2 * sy))
            }
        }
    }
}

@Composable
internal fun FolioRule(modifier: Modifier, color: Color = FolioOchre) {
    Canvas(modifier) {
        val x = center.x
        val y = center.y
        val r = minOf(size.height * .4f, 3.dp.toPx())
        val line = color.copy(alpha = .65f)
        drawLine(line, Offset(0f,y), Offset(x - 2*r,y), .65.dp.toPx())
        drawLine(line, Offset(x+2*r,y), Offset(size.width,y), .65.dp.toPx())
        drawPath(Path().apply {
            moveTo(x-r,y); lineTo(x,y-r); lineTo(x+r,y); lineTo(x,y+r); close()
        }, line, style = Stroke(.70.dp.toPx()))
    }
}
