package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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

@Composable
internal fun GrimoireOpening(onEnter: () -> Unit) {
    val scope = rememberCoroutineScope()
    var entering by remember { mutableStateOf(false) }
    val reveal = remember { Animatable(0f) }
    val closedArt = painterResource(R.drawable.recaster_opening_closed)
    val openArt = painterResource(R.drawable.recaster_opening_open)
    val brass = Color(0xFFEAC78C)
    val leather = Color(0xFF160E12)
    BoxWithConstraints(Modifier.fillMaxSize().background(leather)) {
        Image(closedArt, null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop)
        if (entering) {
            Image(openArt, null, Modifier.matchParentSize(),
                contentScale = ContentScale.Crop, alpha = reveal.value)
            Canvas(Modifier.matchParentSize()) {
                val phase = reveal.value
                val width = size.width * .62f
                val height = size.height * .25f
                val origin = Offset(size.width * .18f, size.height * .36f)
                val arc = phase * 110f
                val opacity = (1f - phase) * .72f
                drawArc(brass.copy(alpha = opacity), 172f, arc, false, origin, Size(width, height),
                    style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                val angle = Math.toRadians((172f + arc).toDouble())
                val tip = origin + Offset(width * (.5f + cos(angle).toFloat() * .5f),
                    height * (.5f + sin(angle).toFloat() * .5f))
                drawCircle(brass.copy(alpha = opacity * .25f), 8.dp.toPx(), tip)
                drawCircle(Ivory.copy(alpha = opacity), 2.4.dp.toPx(), tip)
            }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xC0120B12), .32f to Color.Transparent,
            .69f to Color.Transparent, 1f to Color(0xD9100A10)
        )))
        val narrowOrShort = maxWidth < 350.dp || maxHeight < 510.dp
        val coverTooling = maxHeight >= 310.dp
        val fontScale = LocalDensity.current.fontScale
        val buttonTooling = maxWidth >= 310.dp && fontScale <= 1.55f
        val fontCap = (maxWidth.value * .225f) / fontScale
        val headingSize = minOf(if (narrowOrShort) 54f else 65f, fontCap)
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)) {
            if (coverTooling) {
                RitualFolioCorners(Modifier.matchParentSize().padding(vertical = 12.dp), brass, strength = .34f)
            }
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = if (narrowOrShort) 26.dp else 46.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "ReCaster", Modifier.semantics { heading() },
                    fontFamily = ArcaneDisplay, fontSize = headingSize.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    lineHeight = (headingSize * 1.16f).sp, textAlign = TextAlign.Center, color = Ivory,
                    style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(
                        Color(0xC9291323), Offset(0f, 4f), 16f))
                )
                if (coverTooling) RitualFolioRule(brass, Modifier.size(88.dp, 8.dp))
            }
            val shape = RoundedCornerShape(9.dp)
            Button(
                onClick = {
                    if (!entering) {
                        entering = true
                        if (!ValueAnimator.areAnimatorsEnabled()) onEnter()
                        else scope.launch {
                            reveal.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
                            onEnter()
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = if (narrowOrShort) 24.dp else 39.dp)
                    .widthIn(max = 315.dp).fillMaxWidth(.87f).heightIn(min = 57.dp)
                    .border(1.dp, brass.copy(alpha = .76f), shape),
                enabled = !entering, shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = leather.copy(alpha = .96f), contentColor = Ivory,
                    disabledContainerColor = leather.copy(alpha = .94f), disabledContentColor = Ivory
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (buttonTooling) RitualFolioRule(brass, Modifier.size(23.dp, 7.dp))
                    Text("Enter", fontFamily = ArcaneDisplay, fontSize = 24.sp, lineHeight = 30.sp)
                    if (buttonTooling) RitualFolioRule(brass, Modifier.size(23.dp, 7.dp))
                }
            }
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
