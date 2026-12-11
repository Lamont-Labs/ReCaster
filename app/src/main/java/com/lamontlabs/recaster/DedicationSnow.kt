package com.lamontlabs.recaster

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Artwork-only layer. No touch or accessibility node; real text and controls draw above it.
 * Animation state is read in DrawScope, so particles don't recompose the gift layout.
 */
@Composable
internal fun DedicationSnow(airy: Boolean, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resolver = LocalContext.current.contentResolver
    var active by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var motionEnabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(lifecycle, resolver) {
        val motionObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                motionEnabled = ValueAnimator.areAnimatorsEnabled()
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, _ ->
            active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            motionEnabled = ValueAnimator.areAnimatorsEnabled()
        }
        val watchingMotion = runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, motionObserver
            )
        }.isSuccess
        lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycle.removeObserver(lifecycleObserver)
            if (watchingMotion) resolver.unregisterContentObserver(motionObserver)
        }
    }
    if (!active || !motionEnabled) return

    val flakes = remember { dedicationSnowParticles(4821) }
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val first = withFrameNanos { it }
        var lastPaint = first
        while (true) {
            withFrameNanos { now ->
                // Slow snowfall only needs a 30 Hz redraw, even on high-refresh displays.
                if (now - lastPaint >= 32_000_000L) {
                    seconds = ((now - first) / 1_000_000_000.0).toFloat()
                    lastPaint = now
                }
            }
        }
    }
    Canvas(modifier) {
        if (size.width <= 0 || size.height <= 0) return@Canvas
        val now = seconds
        val scale = (size.width / 390.dp.toPx()).coerceIn(.70f, 1.28f)
        for (flake in flakes) {
            val x = flake.xAt(now)
            val y = flake.yAt(now)
            if (x !in -.014f..1.014f || y !in -.014f..1.014f) continue
            val alpha = flake.alphaAt(now) * dedicationSnowVisibility(x, y, airy)
            if (alpha < .014f) continue
            val tint = flake.tint
            val center = Offset(x * size.width, y * size.height)
            val radius = flake.radiusDp.dp.toPx() * scale
            val frost = Color(red = .76f + .18f * tint, green = .87f + .12f * tint, blue = 1f)
            when (flake.depth) {
                DedicationSnowDepth.FAR -> drawCircle(frost, radius, center, alpha)
                DedicationSnowDepth.MID -> {
                    drawCircle(frost, radius * 1.38f, center, alpha * .15f)
                    drawCircle(frost, radius * .82f, center, alpha * .73f)
                }
                DedicationSnowDepth.NEAR -> {
                    drawCircle(frost, radius * 1.53f, center, alpha * .12f)
                    drawCircle(frost, radius * 1.16f, center, alpha * .21f)
                    drawCircle(frost, radius * .71f, center, alpha * .35f)
                }
            }
        }
    }
}
