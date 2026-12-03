package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original ReCaster spell-card artwork. It creates abstract, name-specific
 * geometric motifs instead of reusing the original app's copyrighted media.
 */
@androidx.compose.runtime.Composable
fun SpellIllustration(name: String, modifier: Modifier = Modifier.fillMaxWidth().height(132.dp)) {
    val seed = name.hashCode() and Int.MAX_VALUE
    val hue = (seed % 360).toFloat()
    val accent = Color.hsv(hue, 0.62f, 0.96f)
    val secondary = Color.hsv((hue + 88f) % 360f, 0.48f, 0.92f)
    val transition = rememberInfiniteTransition(label = "spell illustration")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "spell glyph pulse"
    )

    Canvas(modifier.clip(RoundedCornerShape(18.dp))) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.36f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                center = center,
                radius = radius * 1.6f
            ),
            radius = radius * 1.6f,
            center = center
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF17101F), Color(0xFF352447), Color(0xFF12101B)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(18.dp.toPx())
        )

        for (scale in listOf(1f, 0.72f, 0.38f)) {
            drawCircle(
                color = accent.copy(alpha = if (scale == 1f) 0.52f else 0.22f),
                radius = radius * scale,
                center = center,
                style = Stroke(width = if (scale == 1f) 1.6.dp.toPx() else 1.dp.toPx())
            )
        }

        val sides = 4 + seed % 5
        val rotation = (seed % 360) * PI / 180.0
        val vertices = List(sides) { index ->
            val angle = rotation + index * 2.0 * PI / sides
            Offset(
                center.x + (cos(angle) * radius * 0.72).toFloat(),
                center.y + (sin(angle) * radius * 0.72).toFloat()
            )
        }
        val motif = Path().apply {
            moveTo(vertices.first().x, vertices.first().y)
            vertices.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(motif, accent.copy(alpha = 0.72f), style = Stroke(width = 1.7.dp.toPx()))
        vertices.forEachIndexed { index, point ->
            val crossIndex = (index + sides / 2).mod(sides)
            drawLine(
                color = secondary.copy(alpha = 0.48f),
                start = point,
                end = vertices[crossIndex],
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(secondary, radius = 2.3.dp.toPx(), center = point)
        }

        val rays = 5 + seed % 4
        repeat(rays) { index ->
            val angle = rotation + index * 2.0 * PI / rays
            val inner = radius * 1.04f
            val outer = radius * (1.15f + (index % 2) * 0.12f)
            drawLine(
                color = accent.copy(alpha = 0.5f),
                start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                strokeWidth = 1.4.dp.toPx()
            )
        }
        drawCircle(Color.White.copy(alpha = 0.82f), radius = 2.6.dp.toPx(), center = center)
    }
}
