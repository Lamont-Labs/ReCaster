package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val OpeningInk = Color(0xFF090F21)
private val OpeningIce = Color(0xFFA9E8FF)

@Composable
internal fun GrimoireOpening(onEnter: () -> Unit) {
    val scope = rememberCoroutineScope()
    var entering by remember { mutableStateOf(false) }
    val motion = remember { ValueAnimator.areAnimatorsEnabled() }
    val ambient = remember { Animatable(0f) }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(motion) {
        // Let the room settle once, rather than running a permanent animation behind the button.
        if (motion) ambient.animateTo(1f, tween(7800, easing = LinearEasing))
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(OpeningInk)) {
        Image(
            painterResource(R.drawable.recaster_observatory), null,
            Modifier.matchParentSize().graphicsLayer {
                val t = ambient.value
                val activation = reveal.value
                scaleX = 1.028f + t * .035f + activation * .065f
                scaleY = scaleX
                translationY = -size.height * (t * .008f + activation * .013f)
            },
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center
        )
        OpeningAtmosphere(Modifier.matchParentSize(), motion, { ambient.value }, { reveal.value })
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xB0081028), .20f to Color(0x47091329),
            .41f to Color.Transparent, .68f to Color.Transparent,
            .87f to Color(0xC8070C20), 1f to Color(0xF5070C20)
        )))

        val compact = maxWidth < 350.dp || maxHeight < 520.dp
        val short = maxHeight < 410.dp
        val fontScale = LocalDensity.current.fontScale
        val headingSize = minOf(if (compact) 48f else 58f, ((maxWidth.value - 48f) / 5.65f) / fontScale)
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = if (short) 4.dp else if (compact) 18.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (short) 0.dp else 6.dp)
            ) {
                if (!short) ReCasterBrandMark(Modifier.size(if (compact) 42.dp else 53.dp))
                Text(
                    "ReCaster", Modifier.semantics { heading() },
                    fontFamily = ReCasterWordmark, fontSize = headingSize.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    lineHeight = (headingSize * 1.13f).sp, textAlign = TextAlign.Center, color = Ivory,
                    style = androidx.compose.ui.text.TextStyle(shadow = Shadow(
                        Color(0xE4060C11), Offset(0f, 3f), 13f))
                )
                if (!short && fontScale <= 1.6f) Text(
                    "A  W A N D ’ S  C O M P A N I O N",
                    fontFamily = ArcaneReading, fontSize = 11.sp, lineHeight = 16.sp,
                    color = OpeningIce, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            val shape = RoundedCornerShape(6.dp)
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = if (short) 9.dp else if (compact) 22.dp else 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!short) RitualFolioRule(OpeningIce, Modifier.size(63.dp, 7.dp))
                Button(
                    onClick = {
                        if (!entering) {
                            entering = true
                            if (!motion) onEnter()
                            else scope.launch {
                                reveal.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
                                onEnter()
                            }
                        }
                    },
                    modifier = Modifier.widthIn(max = 274.dp).fillMaxWidth(.92f).heightIn(min = 56.dp)
                        .border(1.dp, OpeningIce, shape),
                    enabled = !entering, shape = shape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB9E7FA), contentColor = Color(0xFF0B2035),
                        disabledContainerColor = Color(0xFFD9EFFF), disabledContentColor = Color(0xFF0B2035)
                    )
                ) {
                    Text("Enter", fontFamily = ArcaneReading, fontSize = 20.sp, lineHeight = 26.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OpeningAtmosphere(modifier: Modifier, motion: Boolean, ambient: () -> Float, reveal: () -> Float) {
    Canvas(modifier) {
        val t = ambient()
        val entry = reveal()
        val w = size.width
        val h = size.height
        val settling = 1f - t
        val origin = Offset(w * .49f, h * .56f)
        val atmosphere = Brush.radialGradient(
            0f to Color(0x4261AFFF), .48f to Color(0x25325FCC), 1f to Color.Transparent,
            center = origin + Offset(w * .10f, -h * .04f), radius = (w * .76f).coerceAtLeast(1f)
        )
        drawRect(atmosphere)
        if (!motion) return@Canvas
        // The light travels across the art once; the interface itself never moves.
        val beam = Offset(w * (.20f + t * .60f), h * (.61f - t * .19f))
        val sheen = Brush.radialGradient(
            listOf(Color(0x536ECAFF), Color.Transparent), center = beam,
            radius = (w * .29f).coerceAtLeast(1f)
        )
        drawRect(sheen, alpha = sin(Math.PI * t).toFloat().coerceIn(0f, 1f) * .48f)
        repeat(11) { i ->
            val phase = (i * 7 % 11) / 11f
            val angle = i * 2.39996 + (t * .9f + entry * 1.4f)
            val drift = phase * .62f + t * .26f + entry * .56f
            val point = origin + Offset(
                cos(angle).toFloat() * drift * w * .50f,
                sin(angle).toFloat() * drift * h * .18f - t * h * .054f
            )
            val flicker = .35f + .65f * sin((phase + t) * Math.PI).toFloat().let { it * it }
            val light = (settling * flicker + entry * .65f).coerceIn(0f, 1f)
            val spark = (.50f + (i % 4) * .24f).dp.toPx()
            drawCircle(OpeningIce.copy(alpha = light * .085f), spark * 4, point)
            drawCircle(Ivory.copy(alpha = light * .45f), spark, point)
        }
        if (entry > 0f) {
            val halo = Brush.radialGradient(listOf(Color(0xFF63BEFF), Color.Transparent),
                center = origin, radius = w * (.27f + entry * .60f))
            drawRect(halo, alpha = .50f * sin(entry * Math.PI * .64).toFloat())
        }
    }
}

/** Decorative folio tooling shared by the cover and the first-cast pages. */
@Composable
internal fun RitualFolioCorners(modifier: Modifier, tint: Color, strength: Float = .45f) {
    Canvas(modifier) {
        val inset = 5.dp.toPx()
        val arm = minOf(19.dp.toPx(), size.minDimension * .18f)
        if (size.minDimension <= inset * 2) return@Canvas
        val stroke = .65.dp.toPx()
        val ink = tint.copy(alpha = strength)
        for ((x, dx) in listOf(inset to 1f, size.width - inset to -1f)) {
            for ((y, dy) in listOf(inset to 1f, size.height - inset to -1f)) {
                drawLine(ink, Offset(x, y + arm * dy), Offset(x, y), stroke, StrokeCap.Round)
                drawLine(ink, Offset(x, y), Offset(x + arm * dx, y), stroke, StrokeCap.Round)
                drawCircle(ink, 1.dp.toPx(), Offset(x + 4.dp.toPx() * dx, y + 4.dp.toPx() * dy))
            }
        }
    }
}

@Composable
internal fun RitualFolioRule(tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val ink = tint.copy(alpha = .64f)
        val edge = minOf(2.4.dp.toPx(), size.minDimension / 3f)
        val line = .65.dp.toPx()
        drawLine(ink, Offset(0f, center.y), Offset(center.x - edge * 2, center.y), line)
        drawLine(ink, Offset(center.x + edge * 2, center.y), Offset(size.width, center.y), line)
        val lozenge = Path().apply {
            moveTo(center.x, center.y - edge)
            lineTo(center.x + edge, center.y)
            lineTo(center.x, center.y + edge)
            lineTo(center.x - edge, center.y)
            close()
        }
        drawPath(lozenge, ink, style = Stroke(line))
    }
}
