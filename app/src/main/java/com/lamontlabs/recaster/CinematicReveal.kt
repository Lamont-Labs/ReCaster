package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One finite, decorative scene reveal. No recognition data, sound, haptics or input
 * is attached to the animation. Android's animation-disabled setting settles it immediately.
 */
@Composable
internal fun paintedReveal(scene: Any, enabled: Boolean = true): State<Float> {
    val animate = remember(scene, enabled) { enabled && ValueAnimator.areAnimatorsEnabled() }
    val reveal = remember(scene, animate) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(scene, animate) {
        if (animate) {
            reveal.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
        }
    }
    return remember(reveal) { derivedStateOf { reveal.value } }
}

internal data class SceneCamera(val scale: Float, val verticalOffset: Float)

internal fun entranceCamera(progress: Float): SceneCamera {
    val remaining = 1f - progress.coerceIn(0f, 1f)
    return SceneCamera(scale = 1f + 0.065f * remaining, verticalOffset = -0.022f * remaining)
}

/** Only painted art moves; title, action positions, and accessibility bounds stay fixed. */
internal fun Modifier.paintedCamera(reveal: State<Float>): Modifier = graphicsLayer {
    val camera = entranceCamera(reveal.value)
    scaleX = camera.scale
    scaleY = camera.scale
    translationY = size.height * camera.verticalOffset
}

@Composable
internal fun SceneEmbers(modifier: Modifier, reveal: State<Float>, tint: Color) {
    Canvas(modifier) {
        val phase = reveal.value.coerceIn(0f, 1f)
        // Stable placement across launches and screenshot tests; no perpetual animation.
        repeat(24) { index ->
            val fraction = ((index * 103 + 11) % 127) / 127f
            val x = ((index * 67 + 19) % 139) / 139f
            val y = (0.13f + fraction * 0.75f) * size.height
            val travel = 0.015f * size.height * phase * (1f + (index % 4) / 4f)
            val radius = (0.45f + (index % 4) * 0.28f).dp.toPx()
            drawCircle(tint.copy(alpha = (0.12f + (index % 5) * 0.078f) * phase),
                radius = radius, center = Offset(x * size.width, y - travel))
        }
    }
}

/** Thin, split corner rules carry the folio's tooling into the scene without obscuring its art. */
@Composable
internal fun SceneEngraving(
    modifier: Modifier,
    tint: Color,
    inset: Dp
) {
    Canvas(modifier) {
        val padding = inset.toPx()
        val edge = Size(size.width - 2f * padding, size.height - 2f * padding)
        if (edge.width <= 0f || edge.height <= 0f) return@Canvas
        val arm = minOf(12.dp.toPx(), edge.minDimension * .18f)
        val stroke = .65.dp.toPx()
        drawRoundRect(
            tint.copy(alpha = .27f), topLeft = Offset(padding, padding), size = edge,
            cornerRadius = CornerRadius(5.dp.toPx()),
            style = Stroke(stroke)
        )
        for (i in 0..3) {
            val signX = if (i % 2 == 0) 1f else -1f
            val signY = if (i < 2) 1f else -1f
            val x = if (i % 2 == 0) padding else size.width - padding
            val y = if (i < 2) padding else size.height - padding
            val offset = 2.dp.toPx()
            val origin = Offset(x + offset * signX, y + offset * signY)
            drawLine(tint.copy(alpha = .53f), origin + Offset(0f, arm * signY),
                origin + Offset(0f, 5.dp.toPx() * signY), stroke)
            drawLine(tint.copy(alpha = .53f), origin + Offset(arm * signX, 0f),
                origin + Offset(5.dp.toPx() * signX, 0f), stroke)
        }
    }
}
