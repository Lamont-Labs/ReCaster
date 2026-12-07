package com.lamontlabs.recaster

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalTextApi::class)
internal val ArcaneDisplay = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.cormorant_garamond, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)
@OptIn(ExperimentalTextApi::class)
internal val ArcaneReading = FontFamily(
    Font(R.font.source_sans_3, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.source_sans_3, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.source_sans_3, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.source_sans_3, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

internal val MoonlitInk = Color(0xFF100E1C)
internal val MoonlitPanel = Color(0xFF211B31)
internal val MoonlitBlue = Color(0xFFAEBEFF)

internal fun Modifier.arcaneGlass(
    radius: Dp,
    tint: Color = EmberGold,
    filled: Boolean = true,
    emphasis: Float = 1f
): Modifier = this.drawWithCache {
    val rounding = CornerRadius(radius.toPx())
    val inset = 1.3.dp.toPx()
    val glass = Brush.verticalGradient(listOf(MoonlitPanel, Color(0xFF171326), MoonlitInk))
    val reflection = Brush.radialGradient(
        listOf(tint.copy(alpha = .115f * emphasis), Color.Transparent),
        center = Offset(size.width * .33f, -size.height * .12f),
        radius = maxOf(size.width * .74f, size.height * .78f, 1f)
    )
    val edge = Brush.linearGradient(
        0f to tint.copy(alpha = .58f * emphasis),
        .4f to tint.copy(alpha = .22f * emphasis),
        .72f to Color(0xFF483D61).copy(alpha = .42f * emphasis),
        1f to tint.copy(alpha = .14f * emphasis),
        start = Offset.Zero, end = Offset(size.width, size.height)
    )
    val hairline = Brush.horizontalGradient(listOf(Color.Transparent, tint.copy(alpha = .58f * emphasis), Color.Transparent))
    onDrawWithContent {
        if (filled) {
            drawRoundRect(glass, cornerRadius = rounding)
            drawRoundRect(reflection, cornerRadius = rounding)
        }
        drawContent()
        if (size.minDimension > inset * 2) {
            drawRoundRect(edge, topLeft = Offset(inset * .4f, inset * .4f),
                size = Size(size.width - inset * .8f, size.height - inset * .8f),
                cornerRadius = rounding, style = Stroke(.8.dp.toPx()))
            drawLine(hairline, Offset(size.width * .14f, inset),
                Offset(size.width * .86f, inset), strokeWidth = .6.dp.toPx())
        }
    }
}

@Composable
internal fun ArcaneCommandButton(label: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val glow = animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(160), label = "command glow")
    val shape = RoundedCornerShape(12.dp)
    Button(
        onClick = onClick, enabled = enabled, interactionSource = interactions,
        modifier = modifier.heightIn(min = 48.dp).clip(shape).drawWithCache {
            val lacquer = Brush.linearGradient(
                listOf(Color(0xFF42478F), Color(0xFF2F326C), Color(0xFF21244C)),
                start = Offset.Zero, end = Offset(size.width * .88f, size.height)
            )
            val light = Brush.radialGradient(listOf(Color(0xFFADB7FF), Color.Transparent),
                center = Offset(size.width * .48f, 0f), radius = maxOf(size.width * .52f, 1f))
            onDrawWithContent {
                if (enabled) {
                    drawRect(lacquer)
                    drawRect(light, alpha = .12f + glow.value * .12f)
                }
                drawContent()
            }
        }.arcaneGlass(12.dp, if (enabled) MoonlitBlue else LilacMist, filled = false,
            emphasis = if (enabled) 1f else .48f),
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color(0xFFFAF4FF),
            disabledContainerColor = Color(0xFF221C30), disabledContentColor = Color(0xFFB5A8BF))
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}
