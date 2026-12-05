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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
