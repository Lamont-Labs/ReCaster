package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun CopperCornerwork(tint: Color, modifier: Modifier = Modifier, accent: Float = 0.72f) {
    Canvas(modifier) {
        val margin = 9.dp.toPx()
        val extent = 21.dp.toPx().coerceAtMost(size.width / 6f)
        val width = 1.dp.toPx()
        for (i in 0..3) {
            val right = i % 2 == 1
            val bottom = i / 2 == 1
            val origin = Offset(if (right) size.width - margin else margin, if (bottom) size.height - margin else margin)
            val dx = if (right) -1 else 1
            val dy = if (bottom) -1 else 1
            fun pos(x: Float, y: Float) = origin + Offset(x * dx, y * dy)
            val corners = Path().apply {
                moveTo(pos(0f, extent).x, pos(0f, extent).y)
                lineTo(pos(0f, extent * .55f).x, pos(0f, extent * .55f).y)
                quadraticTo(origin.x, origin.y, pos(extent * .55f, 0f).x, pos(extent * .55f, 0f).y)
                lineTo(pos(extent, 0f).x, pos(extent, 0f).y)
            }
            drawPath(corners, tint.copy(alpha = accent), style = Stroke(width, cap = StrokeCap.Round))
            drawCircle(tint.copy(alpha = accent * .78f), width * 1.55f, pos(extent * .32f, extent * .32f))
        }
    }
}

@Composable
internal fun EditionDivider(title: String, modifier: Modifier = Modifier, tint: Color = EmberGold) {
    Row(modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent,tint.copy(alpha=.48f)))))
        Text(title, color = tint, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(tint.copy(alpha=.48f),Color.Transparent))))
    }
}

@Composable
internal fun EditionSurface(
    modifier: Modifier = Modifier, tint: Color = EmberGold, content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xFF30213C),Color(0xFF1B1124))))
        .border(1.dp, tint.copy(alpha = 0.35f), shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}

@Composable
internal fun EditionStat(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(modifier.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = Ivory, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(label, color = tint, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}
