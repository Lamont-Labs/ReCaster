package com.lamontlabs.recaster

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal enum class DedicationSnowDepth { FAR, MID, NEAR }

internal data class DedicationFlake(
    val depth: DedicationSnowDepth,
    val xOrigin: Float,
    val yOrigin: Float,
    val phase: Float,
    val fallPerSecond: Float,
    val windPerSecond: Float,
    val sway: Float,
    val swayFrequency: Float,
    val radiusDp: Float,
    val opacity: Float,
    val tint: Float
) {
    fun xAt(seconds: Float): Float = paddedWrap(
        xOrigin + seconds * windPerSecond + sway * sin(seconds * swayFrequency + phase)
    )

    fun yAt(seconds: Float): Float = paddedWrap(
        yOrigin + seconds * fallPerSecond + .003f * sin(seconds * .83f + phase)
    )

    fun alphaAt(seconds: Float): Float =
        opacity * (.78f + .22f * sin(phase + seconds * .83f))
}

private fun paddedWrap(value: Float): Float = ((value + .08f) % 1.16f + 1.16f) % 1.16f - .08f

internal fun dedicationSnowParticles(seed: Int): List<DedicationFlake> {
    val rng = Random(seed)
    fun between(min: Float, max: Float) = min + (max - min) * rng.nextFloat()
    return buildList {
        fun tier(depth: DedicationSnowDepth, count: Int, speed: Float, radius: Float) {
            repeat(count) {
                add(DedicationFlake(
                    depth = depth,
                    xOrigin = between(-.08f, 1.08f),
                    yOrigin = between(-.08f, 1.08f),
                    phase = between(0f, 6.2832f),
                    fallPerSecond = speed * between(.64f, 1.43f),
                    windPerSecond = speed * between(.04f, .65f),
                    sway = between(.004f, .023f),
                    swayFrequency = between(.45f, 1.25f),
                    radiusDp = radius * between(.65f, 1.42f),
                    opacity = between(.10f, if (depth == DedicationSnowDepth.FAR) .35f else .60f),
                    tint = between(.18f, .93f)
                ))
            }
        }
        tier(DedicationSnowDepth.FAR, 76, .012f, .35f)
        tier(DedicationSnowDepth.MID, 48, .031f, .79f)
        tier(DedicationSnowDepth.NEAR, 20, .067f, 2.13f)
    }
}

private fun snowEase(edgeStart: Float, edgeEnd: Float, value: Float): Float {
    val t = ((value - edgeStart) / (edgeEnd - edgeStart)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Preserve the text, signature and control area at normal and enlarged type sizes. */
internal fun dedicationSnowVisibility(x: Float, y: Float, airy: Boolean): Float {
    val topFade = if (airy) snowEase(.18f, .31f, y) else snowEase(.14f, .19f, y)
    val openEdge = snowEase(.32f, .47f, abs(x - .5f))
    val safe = 1f - topFade * (1f - openEdge)
    return safe * (1f - .48f * snowEase(.68f, .94f, y))
}
