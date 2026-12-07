package com.lamontlabs.recaster

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.SpiritForm
import com.lamontlabs.recaster.spell.SpiritFormKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpiritFormArtwork(form: SpiritForm, modifier: Modifier = Modifier.fillMaxWidth().height(160.dp), animate: Boolean = true) {
    val hue = ((form.name.hashCode() and Int.MAX_VALUE) % 360).toFloat()
    val spirit = Color.hsv(hue, 0.44f, 0.96f)
    val pulse = if(animate) {
        val transition = rememberInfiniteTransition(label = "spirit form")
        val value by transition.animateFloat(
            initialValue = 0.96f, targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
            label = "spirit glow"
        )
        value
    } else 1f

    Canvas(modifier.clip(RoundedCornerShape(20.dp))) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = size.minDimension * 0.32f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF111724), Color(0xFF203343), Color(0xFF141221))),
            cornerRadius = CornerRadius(20.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(spirit.copy(alpha = 0.28f), Color.Transparent), center, radius * 2.3f * pulse),
            radius = radius * 2.3f * pulse,
            center = center
        )
        drawCircle(spirit.copy(alpha = 0.52f), radius, center, style = Stroke(1.4.dp.toPx()))
        drawCircle(spirit.copy(alpha = 0.2f), radius * 0.72f, center, style = Stroke(1.dp.toPx()))

        val line = spirit.copy(alpha = 0.92f)
        val stroke = 3.dp.toPx()
        when (form.kind) {
            SpiritFormKind.QUADRUPED -> {
                drawOval(line.copy(alpha = 0.36f), Offset(w * 0.28f, h * 0.43f), Size(w * 0.42f, h * 0.25f))
                drawLine(line, Offset(w * 0.59f, h * 0.48f), Offset(w * 0.71f, h * 0.37f), stroke)
                drawCircle(line, h * 0.075f, Offset(w * 0.72f, h * 0.36f))
                listOf(0.35f, 0.47f, 0.58f, 0.66f).forEachIndexed { index, x ->
                    val top = if (index % 2 == 0) 0.61f else 0.59f
                    drawLine(line, Offset(w * x, h * top), Offset(w * (x + if (index % 2 == 0) -0.02f else 0.02f), h * 0.82f), stroke)
                }
                drawLine(line.copy(alpha = 0.75f), Offset(w * 0.29f, h * 0.49f), Offset(w * 0.19f, h * 0.38f), stroke)
                drawCircle(Color.White.copy(alpha = 0.9f), 2.dp.toPx(), Offset(w * 0.75f, h * 0.34f))
            }
            SpiritFormKind.BIRD -> {
                drawOval(line.copy(alpha = 0.36f), Offset(w * 0.38f, h * 0.43f), Size(w * 0.3f, h * 0.22f))
                drawCircle(line, h * 0.07f, Offset(w * 0.67f, h * 0.4f))
                val wing = Path().apply {
                    moveTo(w * 0.48f, h * 0.49f)
                    lineTo(w * 0.25f, h * 0.28f)
                    lineTo(w * 0.4f, h * 0.56f)
                    close()
                }
                drawPath(wing, line.copy(alpha = 0.38f), style = Stroke(stroke))
                val beak = Path().apply {
                    moveTo(w * 0.72f, h * 0.39f)
                    lineTo(w * 0.82f, h * 0.43f)
                    lineTo(w * 0.72f, h * 0.46f)
                    close()
                }
                drawPath(beak, line)
                drawLine(line, Offset(w * 0.48f, h * 0.64f), Offset(w * 0.44f, h * 0.77f), stroke)
                drawLine(line, Offset(w * 0.56f, h * 0.64f), Offset(w * 0.61f, h * 0.77f), stroke)
            }
            SpiritFormKind.AQUATIC -> {
                drawOval(line.copy(alpha = 0.36f), Offset(w * 0.29f, h * 0.42f), Size(w * 0.45f, h * 0.26f))
                val tail = Path().apply {
                    moveTo(w * 0.31f, h * 0.55f)
                    lineTo(w * 0.16f, h * 0.4f)
                    lineTo(w * 0.18f, h * 0.68f)
                    close()
                }
                drawPath(tail, line.copy(alpha = 0.66f))
                val fin = Path().apply {
                    moveTo(w * 0.49f, h * 0.45f)
                    lineTo(w * 0.55f, h * 0.3f)
                    lineTo(w * 0.62f, h * 0.46f)
                    close()
                }
                drawPath(fin, line.copy(alpha = 0.6f))
                drawCircle(Color.White.copy(alpha = 0.9f), 2.dp.toPx(), Offset(w * 0.69f, h * 0.49f))
                repeat(3) { index ->
                    drawCircle(line.copy(alpha = 0.55f), (2 + index).dp.toPx(), Offset(w * (0.78f + index * 0.045f), h * (0.3f + index * 0.12f)))
                }
            }
            SpiritFormKind.REPTILE -> {
                drawOval(line.copy(alpha = 0.34f), Offset(w * 0.3f, h * 0.43f), Size(w * 0.42f, h * 0.22f))
                drawCircle(line, h * 0.07f, Offset(w * 0.72f, h * 0.48f))
                val tail = Path().apply {
                    moveTo(w * 0.31f, h * 0.53f)
                    cubicTo(w * 0.2f, h * 0.52f, w * 0.2f, h * 0.68f, w * 0.11f, h * 0.72f)
                }
                drawPath(tail, line, style = Stroke(stroke))
                listOf(0.39f, 0.58f).forEach { x ->
                    drawLine(line, Offset(w * x, h * 0.6f), Offset(w * (x - 0.08f), h * 0.76f), stroke)
                    drawLine(line, Offset(w * x, h * 0.6f), Offset(w * (x + 0.08f), h * 0.76f), stroke)
                }
            }
            SpiritFormKind.INSECT -> {
                drawOval(line.copy(alpha = 0.42f), Offset(w * 0.46f, h * 0.39f), Size(w * 0.1f, h * 0.36f))
                drawOval(line.copy(alpha = 0.22f), Offset(w * 0.27f, h * 0.33f), Size(w * 0.2f, h * 0.21f), style = Stroke(stroke))
                drawOval(line.copy(alpha = 0.22f), Offset(w * 0.54f, h * 0.33f), Size(w * 0.2f, h * 0.21f), style = Stroke(stroke))
                drawOval(line.copy(alpha = 0.18f), Offset(w * 0.3f, h * 0.5f), Size(w * 0.17f, h * 0.18f), style = Stroke(stroke))
                drawOval(line.copy(alpha = 0.18f), Offset(w * 0.54f, h * 0.5f), Size(w * 0.17f, h * 0.18f), style = Stroke(stroke))
                for (side in listOf(-1f, 1f)) {
                    val antenna = Path().apply {
                        moveTo(w * 0.49f, h * 0.4f)
                        cubicTo(w * (0.49f + side * 0.05f), h * 0.27f, w * (0.49f + side * 0.13f), h * 0.29f, w * (0.49f + side * 0.14f), h * 0.23f)
                    }
                    drawPath(antenna, line, style = Stroke(stroke * 0.65f))
                }
            }
        }
        val orbit = List(4) { index ->
            val angle = index * PI / 2.0
            Offset(center.x + (cos(angle) * radius * 1.22).toFloat(), center.y + (sin(angle) * radius * 1.22).toFloat())
        }
        orbit.forEach { drawCircle(Color.White.copy(alpha = 0.75f), 1.8.dp.toPx(), it) }
    }
}
