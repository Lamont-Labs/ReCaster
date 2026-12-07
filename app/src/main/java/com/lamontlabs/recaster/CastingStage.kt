package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lamontlabs.recaster.spell.ReferencePoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal enum class CastVisualOutcome { MATCHED, UNMATCHED, INCOMPLETE }

internal data class CastVisualResult(val outcome: CastVisualOutcome, val revision: Long, val spell: String? = null)

/** Fit in a symmetric frame without recentering on every incoming point or changing the shape. */
internal fun castingTraceRange(points: List<ReferencePoint>): Double =
    points.maxOfOrNull { maxOf(abs(it.x), abs(it.y)) }?.coerceAtLeast(90.0) ?: 90.0

@Composable
internal fun CastingStage(
    trace: List<ReferencePoint>, connected: Boolean, motion: Boolean, casting: Boolean,
    calibrated: Boolean, touchMask: Int, pending: Boolean, result: CastVisualResult?, lastSpell: String
) {
    val feedback = result.takeIf { connected && !casting }
    val title = when {
        !connected -> "Connect your wand"
        feedback?.outcome == CastVisualOutcome.MATCHED -> feedback.spell.orEmpty()
        feedback?.outcome == CastVisualOutcome.UNMATCHED -> "No spell matched"
        feedback?.outcome == CastVisualOutcome.INCOMPLETE -> "Cast interrupted"
        pending -> "Reading your cast"
        casting -> "Draw your spell"
        else -> "Ready your wand"
    }
    val hint = when {
        !connected -> "Your wand trail will appear here."
        feedback?.outcome == CastVisualOutcome.MATCHED -> "Spell recognized"
        feedback?.outcome == CastVisualOutcome.UNMATCHED -> "Hold steady, then try the movement again."
        feedback?.outcome == CastVisualOutcome.INCOMPLETE -> "Hold steady and draw a complete movement."
        pending -> "Checking for a spell."
        casting && !motion -> "Wand-native casting is available; live motion is not."
        casting -> "Release the grip when the movement is complete."
        !motion -> "Wand-native casting is available; live motion is not."
        calibrated -> "Hold all four grip pads to cast."
        else -> "Hold your wand still, tilted away from vertical."
    }
    val accent = when (feedback?.outcome) {
        CastVisualOutcome.MATCHED -> Color(0xFFACE8D1)
        CastVisualOutcome.UNMATCHED -> Color(0xFFFFC0A8)
        CastVisualOutcome.INCOMPLETE -> Color(0xFFE9D0A1)
        null -> if (casting) Color(0xFFC2D4FF) else EmberGold
    }
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(feedback?.revision) {
        val animate = feedback?.outcome == CastVisualOutcome.MATCHED && ValueAnimator.areAnimatorsEnabled()
        pulse.snapTo(if (animate) 0f else 1f)
        if (animate) pulse.animateTo(1f, tween(durationMillis = 650))
    }

    val frame = RoundedCornerShape(12.dp)
    val statusColor = when {
        !connected -> LilacMist
        casting -> Color(0xFFC2D4FF)
        else -> Color(0xFFACE8D1)
    }
    Box(Modifier.fillMaxWidth().clip(frame).background(Color(0xFF100B18))
        .border(1.dp, EmberGold.copy(alpha = .32f), frame)) {
        PaintedBackdrop(PaintedScene.WAND, Modifier.matchParentSize(), cinematic = false)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xA0130D21), .30f to Color(0xE3100B19),
            .78f to Color(0xD0100B19), 1f to Color(0xFF100B18)
        )))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("THE CASTING CHAMBER", color = EmberGold, letterSpacing = 2.sp,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            Text("Live casting", Modifier.semantics { heading() }, color = Ivory,
                style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center)
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF261D2D))
                    .border(1.dp, statusColor.copy(alpha = .40f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(Modifier.size(8.dp)) {
                    val mark = Path().apply {
                        moveTo(center.x, 0f); lineTo(size.width, center.y)
                        lineTo(center.x, size.height); lineTo(0f, center.y); close()
                    }
                    if (connected) drawPath(mark, statusColor)
                    else drawPath(mark, statusColor, style = Stroke(1.dp.toPx()))
                }
                Text(if (!connected) "Wand offline" else if (casting) "Grip engaged" else "Wand connected",
                    color = statusColor, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }

            val plate = RoundedCornerShape(8.dp)
            Canvas(Modifier.fillMaxWidth().height(222.dp)
                .clip(plate).background(Color(0xB90C0811))
                .border(1.dp, EmberGold.copy(alpha = .24f), plate)
                .semantics {
                    contentDescription = if (!connected || trace.isEmpty()) "Wand trail, no motion shown"
                        else "Projected wand movement trail"
                }) {
                val radius = size.minDimension * .44f
                val motif = EmberGold.copy(alpha = if (casting && motion) .44f else .26f)
                val inset = 7.dp.toPx()
                val cornerArm = 12.dp.toPx()
                for (x in listOf(inset, size.width - inset)) for (y in listOf(inset, size.height - inset)) {
                    val dx = if (x == inset) cornerArm else -cornerArm
                    val dy = if (y == inset) cornerArm else -cornerArm
                    drawLine(motif, Offset(x, y), Offset(x + dx, y), .9.dp.toPx())
                    drawLine(motif, Offset(x, y), Offset(x, y + dy), .9.dp.toPx())
                }
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .12f), Color.Transparent),
                    center = center, radius = radius * 1.1f), radius = radius * 1.1f)
                drawCircle(motif, radius, style = Stroke(.8.dp.toPx()))
                drawCircle(motif.copy(alpha = .14f), radius * .87f, style = Stroke(.7.dp.toPx()))
                repeat(24) { index ->
                    val a = index * PI / 12.0
                    val unit = Offset(cos(a).toFloat(), sin(a).toFloat())
                    drawLine(motif, center + unit * radius * if (index % 6 == 0) 1.06f else 1.02f,
                        center + unit * radius * 1.10f, .9.dp.toPx(), StrokeCap.Round)
                }
                if (!connected || trace.isEmpty()) {
                    val arm = 5.dp.toPx()
                    drawLine(motif, center - Offset(arm, 0f), center + Offset(arm, 0f), 1.dp.toPx())
                    drawLine(motif, center - Offset(0f, arm), center + Offset(0f, arm), 1.dp.toPx())
                    val phase = pulse.value
                    if (feedback?.outcome == CastVisualOutcome.MATCHED && phase < 1f) {
                        drawCircle(accent.copy(alpha = (1f - phase) * .47f), radius * (.12f + phase * .64f),
                            center, style = Stroke(1.4.dp.toPx()))
                    }
                } else {
                    val range = castingTraceRange(trace)
                    fun point(p: ReferencePoint) = center + Offset(
                        (p.x / range).toFloat() * radius * .78f, (p.y / range).toFloat() * radius * .78f
                    )
                    for (i in 1 until trace.size) {
                        val a = point(trace[i - 1])
                        val b = point(trace[i])
                        val strength = .38f + .62f * i / (trace.size - 1)
                        drawLine(accent.copy(alpha = .19f * strength), a, b, 9.dp.toPx(), StrokeCap.Round)
                        drawLine(accent.copy(alpha = strength), a, b, 2.45.dp.toPx(), StrokeCap.Round)
                    }
                    val start = point(trace.first())
                    val end = point(trace.last())
                    drawCircle(accent.copy(alpha = .85f), 4.dp.toPx(), start, style = Stroke(1.2.dp.toPx()))
                    if (trace.size > 1) {
                        drawCircle(accent.copy(alpha = .22f), 9.dp.toPx(), end)
                        drawCircle(Color(0xFFFFFAEC), 3.2.dp.toPx(), end)
                    }
                    val phase = pulse.value
                    if (feedback?.outcome == CastVisualOutcome.MATCHED && phase < 1f) {
                        drawCircle(accent.copy(alpha = (1f - phase) * .65f), (8 + 26 * phase).dp.toPx(),
                            end, style = Stroke(1.4.dp.toPx()))
                    }
                }
            }

            if (connected) Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.semantics { contentDescription = "${Integer.bitCount(touchMask and 15)} of 4 grip pads held" }) {
                repeat(4) { index ->
                    Canvas(Modifier.size(11.dp)) {
                        val lit = touchMask and (1 shl index) != 0
                        drawCircle(accent.copy(alpha = if (lit) .95f else .46f), radius = size.minDimension * .37f,
                            style = if (lit) androidx.compose.ui.graphics.drawscope.Fill else Stroke(1.dp.toPx()))
                    }
                }
            }
            val receipt = RoundedCornerShape(8.dp)
            Column(
                Modifier.fillMaxWidth().clip(receipt)
                    .background(Brush.verticalGradient(listOf(Color(0xFF281E2E), Color(0xFF191320))))
                    .border(1.dp, accent.copy(alpha = .28f), receipt)
                    .padding(horizontal = 13.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center, color = accent)
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = Ivory, textAlign = TextAlign.Center)
            }
            if (lastSpell != "None" && feedback?.outcome != CastVisualOutcome.MATCHED)
                Text("Last recognized: ${lastSpell.substringBefore(" (")}", color = LilacMist,
                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}
