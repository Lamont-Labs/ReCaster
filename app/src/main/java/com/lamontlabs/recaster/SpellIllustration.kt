package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Scene-led ReCaster art, with the original procedural renderer retained for non-spell effects.
 * No proprietary assets from the discontinued app are bundled.
 */
@androidx.compose.runtime.Composable
fun SpellIllustration(
    name: String,
    modifier: Modifier = Modifier.fillMaxWidth().height(168.dp),
    animate: Boolean = true,
    corner: androidx.compose.ui.unit.Dp = 18.dp,
    highDefinition: Boolean = false
) {
    val painted = PaintedSpellCatalog.assetFor(name, detail = highDefinition)
    if (painted != null) {
        Image(
            painter = painterResource(painted), contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(corner)), contentScale = ContentScale.Crop
        )
        return
    }
    // Keep existing procedural effects for non-catalog animation/event names.
    val design = SpellIllustrationSignatures.design(name)
    val normalized = design?.normalizedName ?: name.lowercase(Locale.ROOT)
    val seed = design?.seed ?: (normalized.hashCode() and Int.MAX_VALUE)
    val familyHue = design?.familyHue ?: (seed % 360).toFloat()
    val motif = design?.motif ?: SpellIllustrationSignatures.motifFor(normalized)
    // Keep a recognizable family palette, while giving every spell its own
    // small color signature instead of repeating one tint across a category.
    val hueShift = (seed % 29).toFloat()
    val accent = Color.hsv(
        (familyHue + hueShift) % 360f,
        0.52f + (seed % 13) * 0.018f,
        0.97f
    )
    val secondary = Color.hsv(
        (familyHue + 56f + hueShift * 1.7f) % 360f,
        0.42f + (seed % 9) * 0.022f,
        0.95f
    )
    val pulse = if (animate) {
        val transition = rememberInfiniteTransition(label = "spell illustration")
        transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
            label = "spell artwork pulse"
        ).value
    } else 1f

    Canvas(modifier.clip(RoundedCornerShape(corner))) {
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
        val moteCount = 16 + seed % 13
        for (i in 0 until moteCount) {
            val angle = i * 2.0 * PI / moteCount + (seed % 31) * PI / 180.0
            val distance = radius * (1.38f + ((i * 7 + seed) % 5) * 0.12f)
            drawCircle(
                color = secondary.copy(alpha = 0.24f + ((i + seed) % 4) * 0.08f),
                radius = (0.75f + ((i * 3 + seed) % 4) * 0.38f).dp.toPx(),
                center = Offset(
                    center.x + (cos(angle) * distance).toFloat(),
                    center.y + (sin(angle) * distance * (0.58f + (seed % 5) * 0.045f)).toFloat()
                )
            )
        }

        val stroke = 3.dp.toPx()
        val glowStroke = 12.dp.toPx()
        val orbitCount = 1 + seed % 3
        repeat(orbitCount) { index ->
            val orbitRadius = radius * (1.22f + index * 0.2f)
            val startAngle = (seed % 180) + index * 82f
            drawArc(
                color = secondary.copy(alpha = 0.2f + index * 0.09f),
                startAngle = startAngle,
                sweepAngle = 118f + ((seed shr (index + 2)) and 0x7F).toFloat(),
                useCenter = false,
                topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius * 0.72f),
                size = androidx.compose.ui.geometry.Size(orbitRadius * 2f, orbitRadius * 1.44f),
                style = Stroke(width = if (index == 0) 1.4.dp.toPx() else 0.9.dp.toPx())
            )
        }
        val core = when {
            motif == "nox" -> Offset(center.x - radius * 0.12f, center.y)
            motif == "accio" -> Offset(center.x + radius * 0.48f, center.y)
            else -> center
        }
        drawCircle(accent.copy(alpha = 0.2f), radius = radius * 0.78f, center = core, style = Stroke(glowStroke))

        when (motif) {
            "nox" -> {
                drawCircle(accent.copy(alpha = 0.9f), radius = radius * 0.68f, center = core, style = Stroke(stroke))
                drawCircle(base, radius = radius * 0.62f, center = Offset(core.x + radius * 0.42f, core.y - radius * 0.2f))
                drawCircle(secondary.copy(alpha = 0.8f), radius = radius * 0.09f, center = Offset(center.x - radius * 1.1f, center.y - radius * 0.7f))
            }
            "lumos" -> {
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
            "accio" -> {
                repeat(5) { index ->
                    val path = Path().apply {
                        moveTo(size.width * (0.05f + index * 0.02f), size.height * (0.2f + index * 0.14f))
                        cubicTo(size.width * 0.34f, size.height * (0.04f + index * 0.19f), size.width * 0.58f, size.height * (0.25f + index * 0.11f), core.x, core.y)
                    }
                    drawPath(path, accent.copy(alpha = 0.38f + index * 0.1f), style = Stroke(width = if (index == 2) glowStroke else stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                drawCircle(Color(0xFFFFF2C7), radius = radius * 0.22f, center = core)
            }
            "spirit" -> {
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
            "shield" -> {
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
            "flame" -> {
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
            "feather" -> {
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
            "disarm" -> {
                val diagonal = Path().apply {
                    moveTo(center.x - radius * 1.1f, center.y + radius * 0.85f)
                    cubicTo(center.x - radius * 0.38f, center.y + radius * 0.35f, center.x + radius * 0.3f, center.y - radius * 0.42f, center.x + radius * 1.1f, center.y - radius * 0.85f)
                }
                drawPath(diagonal, accent.copy(alpha = 0.32f), style = Stroke(width = glowStroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawPath(diagonal, accent, style = Stroke(width = stroke * 1.2f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawLine(secondary, Offset(center.x - radius * 0.65f, center.y - radius * 0.85f), Offset(center.x + radius * 0.65f, center.y + radius * 0.85f), strokeWidth = stroke)
                drawCircle(Color.White, radius = radius * 0.14f, center = center)
            }
            "procedural" -> {
                val rotation = (seed % 360) * PI / 180.0
                when (seed % 4) {
                    0 -> {
                        val loops = 2 + (seed / 7) % 3
                        val spiral = Path().apply {
                            for (step in 0..72) {
                                val progress = step / 72f
                                val angle = rotation + progress * loops * 2.0 * PI
                                val distance = radius * (0.12f + progress * 0.72f)
                                val point = Offset(
                                    center.x + (cos(angle) * distance).toFloat(),
                                    center.y + (sin(angle) * distance).toFloat()
                                )
                                if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                            }
                        }
                        drawPath(spiral, accent.copy(alpha = 0.88f), style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        drawCircle(secondary, radius = radius * 0.14f, center = center)
                    }
                    1 -> {
                        val petals = 5 + (seed / 11) % 5
                        repeat(petals) { index ->
                            val angle = rotation + index * 2.0 * PI / petals
                            val end = Offset(
                                center.x + (cos(angle) * radius * 0.82f).toFloat(),
                                center.y + (sin(angle) * radius * 0.82f).toFloat()
                            )
                            val petal = Path().apply {
                                moveTo(center.x, center.y)
                                quadraticTo(
                                    center.x + (cos(angle - 0.32) * radius * 0.82).toFloat(),
                                    center.y + (sin(angle - 0.32) * radius * 0.82).toFloat(),
                                    end.x, end.y
                                )
                                quadraticTo(
                                    center.x + (cos(angle + 0.32) * radius * 0.82).toFloat(),
                                    center.y + (sin(angle + 0.32) * radius * 0.82).toFloat(),
                                    center.x, center.y
                                )
                            }
                            drawPath(petal, accent.copy(alpha = 0.72f), style = Stroke(width = stroke * 0.8f))
                            drawCircle(secondary, radius = 2.1.dp.toPx(), center = end)
                        }
                    }
                    2 -> {
                        val turns = 5 + seed % 4
                        val bolt = Path().apply {
                            moveTo(center.x - radius * 0.74f, center.y + radius * 0.68f)
                            for (index in 0..turns) {
                                val fraction = index.toFloat() / turns
                                val x = center.x - radius * 0.74f + radius * 1.48f * fraction
                                val offset = if ((index + seed) % 2 == 0) -0.68f else 0.68f
                                lineTo(x, center.y + radius * offset)
                            }
                        }
                        drawPath(bolt, accent.copy(alpha = 0.86f), style = Stroke(width = stroke * 1.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        drawCircle(secondary.copy(alpha = 0.9f), radius = radius * 0.11f, center = center)
                    }
                    else -> {
                        val sides = 5 + seed % 5
                        val vertices = List(sides) { index ->
                            val angle = rotation + index * 2.0 * PI / sides
                            val variation = 0.56f + ((index * 3 + seed) % 5) * 0.085f
                            Offset(
                                center.x + (cos(angle) * radius * variation).toFloat(),
                                center.y + (sin(angle) * radius * variation).toFloat()
                            )
                        }
                        val motif = Path().apply {
                            moveTo(vertices.first().x, vertices.first().y)
                            vertices.drop(1).forEach { lineTo(it.x, it.y) }
                            close()
                        }
                        drawPath(motif, accent.copy(alpha = 0.82f), style = Stroke(width = stroke * 0.9f))
                        vertices.forEachIndexed { index, point ->
                            val crossIndex = (index + 1 + seed % (sides - 1)).mod(sides)
                            drawLine(secondary.copy(alpha = 0.58f), point, vertices[crossIndex], strokeWidth = 1.dp.toPx())
                            drawCircle(secondary, radius = 2.dp.toPx(), center = point)
                        }
                        drawCircle(accent.copy(alpha = 0.25f), radius = radius * (0.2f + (seed % 4) * 0.08f), center = center)
                    }
                }
            }
        }
        drawCircle(Color.White.copy(alpha = 0.82f), radius = 2.4.dp.toPx(), center = center)
    }
}
