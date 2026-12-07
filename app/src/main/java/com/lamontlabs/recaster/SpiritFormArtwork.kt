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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.PatronusPortraits
import com.lamontlabs.recaster.spell.SpiritForm

@Composable
fun SpiritFormArtwork(
    form: SpiritForm,
    modifier: Modifier = Modifier.fillMaxWidth().height(160.dp),
    animate: Boolean = true
) {
    val artwork = remember(form) {
        val portrait = PatronusPortraits[form]
        PathParser().parsePathString(portrait.silhouette).toPath() to
            PathParser().parsePathString(portrait.contours).toPath()
    }
    val mist = remember {
        Path().apply {
            moveTo(-4f, 83f)
            cubicTo(33f, 104f, 48f, 64f, 95f, 65f)
            cubicTo(127f, 65f, 143f, 81f, 166f, 51f)
        }
    }
    val motes = remember(form) {
        val rng = kotlin.random.Random(form.name.hashCode())
        List(25) {
            Triple(rng.nextFloat() * 160f, 9f + rng.nextFloat() * 79f, .28f + rng.nextFloat() * .78f)
        }
    }
    val pulse = if (animate) {
        val transition = rememberInfiniteTransition(label = "patronus light")
        val light by transition.animateFloat(
            initialValue = .82f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
            label = "breathing light"
        )
        light
    } else .94f

    // A single silver-blue palette makes the animal's shape, not a random color, its identity.
    val icy = Color(0xFF9DEBFF)
    val rim = Color(0xFFE4FBFF)
    val deep = Color(0xFF2882B3)
    Canvas(modifier.clip(RoundedCornerShape(10.dp))) {
        val w = size.width
        val h = size.height
        val center = Offset(w * .52f, h * .5f)
        drawRect(Brush.linearGradient(
            listOf(Color(0xFF071221), Color(0xFF10243F), Color(0xFF090F1E)),
            start = Offset(0f, 0f), end = Offset(w, h)
        ))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF3297CA).copy(alpha = .32f * pulse), Color.Transparent),
                center = center, radius = maxOf(w, h) * .50f
            ), center = center, radius = maxOf(w, h) * .50f
        )
        val scale = minOf(w / 169f, h / 100f)
        withTransform({
            translate((w - 160f * scale) / 2f, (h - 96f * scale) / 2f)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawPath(mist, deep.copy(alpha = .17f), style = Stroke(9f, cap = StrokeCap.Round))
            drawPath(mist, icy.copy(alpha = .23f * pulse), style = Stroke(.8f, cap = StrokeCap.Round))
            motes.forEach { (x, y, r) ->
                drawCircle(icy.copy(alpha = (.18f + r * .35f) * pulse), r, Offset(x, y))
            }
            val (animal, contour) = artwork
            // Layered feathered edge gives a glow without allocating per-tile bitmap shaders.
            drawPath(animal, deep.copy(alpha = .11f * pulse), style = Stroke(8f, join = StrokeJoin.Round))
            drawPath(animal, icy.copy(alpha = .15f * pulse), style = Stroke(3.4f, join = StrokeJoin.Round))
            drawPath(animal, Brush.linearGradient(
                0f to Color(0xFFF0FEFF), .4f to Color(0xFFB1E9F9),
                .72f to Color(0xFF6DAACE), 1f to Color(0xFF265D86),
                start = Offset(92f, 8f), end = Offset(64f, 96f)
            ))
            clipPath(animal) {
                drawPath(contour, Color(0xFF204455).copy(alpha = .77f),
                    style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(contour, icy.copy(alpha = .36f), style = Stroke(.52f, cap = StrokeCap.Round))
                motes.forEach { (x, y, r) ->
                    drawCircle(rim.copy(alpha = .43f * pulse), r * .55f, Offset(x, y))
                }
            }
            drawPath(animal, rim.copy(alpha = .74f), style = Stroke(.72f, join = StrokeJoin.Round))
        }
    }
}
