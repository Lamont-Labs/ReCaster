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
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original ReCaster spell-card artwork. Each spell has a recognizable,
 * name-specific magical motif; no proprietary app artwork is reused.
 */
@androidx.compose.runtime.Composable
fun SpellIllustration(name: String, modifier: Modifier = Modifier.fillMaxWidth().height(168.dp)) {
    val seed = name.hashCode() and Int.MAX_VALUE
    val normalized = name.lowercase()
    val (accent, secondary) = when {
        normalized.contains("lumos") || normalized == "nox" ->
            Color(0xFFFFD982) to Color(0xFF9CEBFF)
        normalized.contains("expecto") || normalized.contains("patronum") ->
            Color(0xFF7FE5E0) to Color(0xFFC6A8FF)
        normalized.contains("incendio") || normalized.contains("confringo") ||
            normalized.contains("bombarda") || normalized.contains("stupefy") ->
            Color(0xFFFF795F) to Color(0xFFFFD28A)
        normalized.contains("protego") || normalized.contains("salvio") ->
            Color(0xFF7ED7FF) to Color(0xFFC2B4FF)
        normalized.contains("accio") || normalized.contains("wingardium") ->
            Color(0xFFD7C4FF) to Color(0xFFFFD982)
        else -> {
            val hue = (seed % 360).toFloat()
            Color.hsv(hue, 0.56f, 0.98f) to Color.hsv((hue + 54f) % 360f, 0.5f, 0.95f)
        }
    }
    val transition = rememberInfiniteTransition(label = "spell illustration")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "spell artwork pulse"
    )

    Canvas(modifier.clip(RoundedCornerShape(18.dp))) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.31f * pulse
        val base = Color(0xFF17101F)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF342347), base, Color(0xFF111522)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(18.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.08f), Color.Transparent),
                center = center,
                radius = radius * 2.15f
            ),
            radius = radius * 2.15f,
            center = center
        )
        for (i in 0 until 24) {
            val angle = i * PI / 12.0
            val distance = radius * (1.45f + (i % 3) * 0.16f)
            drawCircle(
                color = secondary.copy(alpha = 0.28f + (i % 3) * 0.08f),
                radius = (0.8f + (i % 3) * 0.45f).dp.toPx(),
                center = Offset(
                    center.x + (cos(angle) * distance).toFloat(),
                    center.y + (sin(angle) * distance * 0.72f).toFloat()
                )
            )
        }

        val stroke = 3.dp.toPx()
        val glowStroke = 12.dp.toPx()
        val core = when {
            normalized == "nox" -> Offset(center.x - radius * 0.12f, center.y)
            normalized.contains("accio") -> Offset(center.x + radius * 0.48f, center.y)
            else -> center
        }
        drawCircle(accent.copy(alpha = 0.2f), radius = radius * 0.78f, center = core, style = Stroke(glowStroke))

        when {
            normalized == "nox" -> {
                drawCircle(accent.copy(alpha = 0.9f), radius = radius * 0.68f, center = core, style = Stroke(stroke))
                drawCircle(base, radius = radius * 0.62f, center = Offset(core.x + radius * 0.42f, core.y - radius * 0.2f))
                drawCircle(secondary.copy(alpha = 0.8f), radius = radius * 0.09f, center = Offset(center.x - radius * 1.1f, center.y - radius * 0.7f))
            }
            normalized.contains("lumos") -> {
                drawCircle(accent.copy(alpha = 0.34f), radius = radius * 0.62f, center = center)
                drawCircle(Color(0xFFFFF2C7), radius = radius * 0.28f, center = center)
                repeat(20) { index ->
                    val angle = index * PI / 10.0
                    val inner = radius * 0.78f
                    val outer = radius * (1.05f + if (index % 2 == 0) 0.42f else 0.14f)
                    drawLine(
                        accent.copy(alpha = if (index % 2 == 0) 0.94f else 0.52f),
                        Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                        Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                        strokeWidth = if (index % 2 == 0) 2.2.dp.toPx() else 1.1.dp.toPx()
                    )
                }
            }
            normalized.contains("accio") -> {
                repeat(5) { index ->
                    val path = Path().apply {
                        moveTo(size.width * (0.05f + index * 0.02f), size.height * (0.2f + index * 0.14f))
                        cubicTo(size.width * 0.34f, size.height * (0.04f + index * 0.19f), size.width * 0.58f, size.height * (0.25f + index * 0.11f), core.x, core.y)
                    }
                    drawPath(path, accent.copy(alpha = 0.38f + index * 0.1f), style = Stroke(width = if (index == 2) glowStroke else stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                drawCircle(Color(0xFFFFF2C7), radius = radius * 0.22f, center = core)
            }
            normalized.contains("expecto") || normalized.contains("patronum") -> {
                val spirit = Path().apply {
                    moveTo(center.x, center.y + radius * 0.95f)
                    cubicTo(center.x - radius * 0.18f, center.y + radius * 0.36f, center.x - radius * 0.62f, center.y + radius * 0.22f, center.x - radius * 0.68f, center.y - radius * 0.28f)
                    cubicTo(center.x - radius * 0.72f, center.y - radius * 0.75f, center.x - radius * 0.22f, center.y - radius * 0.9f, center.x, center.y - radius * 0.42f)
                    cubicTo(center.x + radius * 0.22f, center.y - radius * 0.9f, center.x + radius * 0.72f, center.y - radius * 0.75f, center.x + radius * 0.68f, center.y - radius * 0.28f)
                    cubicTo(center.x + radius * 0.62f, center.y + radius * 0.22f, center.x + radius * 0.18f, center.y + radius * 0.36f, center.x, center.y + radius * 0.95f)
                    close()
                }
                drawPath(spirit, accent.copy(alpha = 0.22f), style = Fill)
                drawPath(spirit, accent, style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawCircle(Color.White.copy(alpha = 0.92f), radius = 3.dp.toPx(), center = Offset(center.x - radius * 0.22f, center.y - radius * 0.16f))
                drawCircle(Color.White.copy(alpha = 0.92f), radius = 3.dp.toPx(), center = Offset(center.x + radius * 0.22f, center.y - radius * 0.16f))
            }
            normalized.contains("protego") || normalized.contains("salvio") -> {
                val shield = Path().apply {
                    moveTo(center.x, center.y - radius)
                    cubicTo(center.x + radius * 0.38f, center.y - radius * 0.62f, center.x + radius * 0.76f, center.y - radius * 0.7f, center.x + radius * 0.78f, center.y - radius * 0.56f)
                    lineTo(center.x + radius * 0.68f, center.y + radius * 0.22f)
                    cubicTo(center.x + radius * 0.58f, center.y + radius * 0.65f, center.x + radius * 0.16f, center.y + radius * 0.9f, center.x, center.y + radius)
                    cubicTo(center.x - radius * 0.16f, center.y + radius * 0.9f, center.x - radius * 0.58f, center.y + radius * 0.65f, center.x - radius * 0.68f, center.y + radius * 0.22f)
                    lineTo(center.x - radius * 0.78f, center.y - radius * 0.56f)
                    cubicTo(center.x - radius * 0.76f, center.y - radius * 0.7f, center.x - radius * 0.38f, center.y - radius * 0.62f, center.x, center.y - radius)
                    close()
                }
                drawPath(shield, accent.copy(alpha = 0.12f), style = Fill)
                drawPath(shield, accent, style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawCircle(secondary.copy(alpha = 0.84f), radius = radius * 0.08f, center = center)
            }
            normalized.contains("incendio") || normalized.contains("confringo") || normalized.contains("bombarda") || normalized.contains("stupefy") -> {
                repeat(3) { layer ->
                    val flame = Path().apply {
                        moveTo(center.x, center.y + radius * 0.88f)
                        cubicTo(center.x - radius * 0.75f, center.y + radius * 0.34f, center.x - radius * (0.2f + layer * 0.1f), center.y - radius * 0.18f, center.x - radius * 0.08f, center.y - radius)
                        cubicTo(center.x + radius * 0.45f, center.y - radius * 0.28f, center.x + radius * 0.12f, center.y + radius * 0.02f, center.x + radius * 0.65f, center.y + radius * 0.4f)
                        cubicTo(center.x + radius * 0.68f, center.y + radius * 0.75f, center.x + radius * 0.25f, center.y + radius * 0.88f, center.x, center.y + radius * 0.88f)
                    }
                    drawPath(flame, if (layer == 0) accent.copy(alpha = 0.88f) else secondary.copy(alpha = 0.44f), style = Stroke(width = if (layer == 0) stroke else stroke * 0.72f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
            }
            normalized.contains("wingardium") -> {
                val feather = Path().apply {
                    moveTo(center.x - radius * 0.5f, center.y + radius * 0.85f)
                    cubicTo(center.x - radius * 0.16f, center.y + radius * 0.2f, center.x - radius * 0.1f, center.y - radius * 0.55f, center.x + radius * 0.42f, center.y - radius)
                    cubicTo(center.x + radius * 0.62f, center.y - radius * 0.15f, center.x + radius * 0.44f, center.y + radius * 0.56f, center.x - radius * 0.5f, center.y + radius * 0.85f)
                }
                drawPath(feather, accent.copy(alpha = 0.3f), style = Fill)
                drawPath(feather, Color(0xFFFFF4D5), style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawLine(secondary, Offset(center.x - radius * 0.5f, center.y + radius * 0.85f), Offset(center.x + radius * 0.42f, center.y - radius), strokeWidth = 1.5.dp.toPx())
                for (i in 1..4) drawCircle(secondary, radius = 2.dp.toPx(), center = Offset(center.x + radius * (0.3f + i * 0.15f), center.y - radius * (0.5f + i * 0.13f)))
            }
            normalized.contains("expelliarmus") -> {
                val diagonal = Path().apply {
                    moveTo(center.x - radius * 1.1f, center.y + radius * 0.85f)
                    cubicTo(center.x - radius * 0.38f, center.y + radius * 0.35f, center.x + radius * 0.3f, center.y - radius * 0.42f, center.x + radius * 1.1f, center.y - radius * 0.85f)
                }
                drawPath(diagonal, accent.copy(alpha = 0.32f), style = Stroke(width = glowStroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawPath(diagonal, accent, style = Stroke(width = stroke * 1.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawLine(secondary, Offset(center.x - radius * 0.65f, center.y - radius * 0.85f), Offset(center.x + radius * 0.65f, center.y + radius * 0.85f), strokeWidth = stroke)
                drawCircle(Color.White, radius = radius * 0.14f, center = center)
            }
            else -> {
                val rotation = (seed % 360) * PI / 180.0
                for (scale in listOf(1f, 0.72f, 0.42f)) {
                    drawCircle(accent.copy(alpha = if (scale == 1f) 0.74f else 0.3f), radius = radius * scale, center = center, style = Stroke(width = if (scale == 1f) stroke else 1.dp.toPx()))
                }
                val sides = 5 + seed % 4
                val vertices = List(sides) { index ->
                    val angle = rotation + index * 2.0 * PI / sides
                    Offset(center.x + (cos(angle) * radius * 0.75f).toFloat(), center.y + (sin(angle) * radius * 0.75f).toFloat())
                }
                val motif = Path().apply {
                    moveTo(vertices.first().x, vertices.first().y)
                    vertices.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(motif, accent.copy(alpha = 0.76f), style = Stroke(width = stroke * 0.8f))
                vertices.forEachIndexed { index, point ->
                    val crossIndex = (index + sides / 2).mod(sides)
                    drawLine(secondary.copy(alpha = 0.5f), point, vertices[crossIndex], strokeWidth = 1.dp.toPx())
                    drawCircle(secondary, radius = 2.dp.toPx(), center = point)
                }
            }
        }
        drawCircle(Color.White.copy(alpha = 0.82f), radius = 2.4.dp.toPx(), center = center)
    }
}
