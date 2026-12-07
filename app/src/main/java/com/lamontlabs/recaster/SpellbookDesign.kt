package com.lamontlabs.recaster

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.MovementGuideCatalog
import com.lamontlabs.recaster.spell.MovementGuideOrigin
import com.lamontlabs.recaster.spell.SpellJourneyStatus
import com.lamontlabs.recaster.spell.SpellSeal

private val BookInk = Color(0xFF100B18)
private val Parchment = Color(0xFFFFF3DC)
private val BookGold = Color(0xFFE9C77B)
private val ArtFade = Brush.verticalGradient(
    0f to Color.Transparent,
    .28f to Color.Transparent,
    .64f to Color(0x500C0812),
    1f to Color(0xF8100B18)
)
private val StudyFade = Brush.verticalGradient(
    0f to Color(0x66100B18),
    .19f to Color.Transparent,
    .53f to Color(0x300C0812),
    .79f to Color(0xC0121021),
    1f to BookInk
)

@Composable
internal fun SpellGalleryTile(
    name: String, onOpen: () -> Unit, modifier: Modifier = Modifier,
    journey: SpellJourneyStatus? = null
) {
    val shape = RoundedCornerShape(7.dp)
    BoxWithConstraints(modifier) {
        // Portrait panels follow the original boards, but can grow for longer labels.
        val panelHeight = (maxWidth * 1.43f).coerceIn(174.dp, 265.dp)
        Box(
            Modifier.fillMaxWidth().heightIn(min = panelHeight)
                .clip(shape).background(BookInk)
                .border(1.dp, if (journey?.mastered == true) BookGold.copy(alpha = .64f)
                    else Parchment.copy(alpha = .14f), shape)
                .clickable(role = Role.Button, onClickLabel = "Open spell study", onClick = onOpen)
        ) {
            SpellIllustration(name, Modifier.matchParentSize(), animate = false, corner = 0.dp)
            Box(Modifier.matchParentSize().background(ArtFade))
            journey?.seal?.let { seal ->
                SpellStateSeal(seal, Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 11.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SpellGestureMark(name, Modifier.size(58.dp))
                Text(
                    name, style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif, textAlign = TextAlign.Center, color = Parchment
                )
                journey?.let {
                    Text(when {
                        it.mastered -> "Mastered"
                        !it.unlocked -> "Unlocks at level ${it.requiredLevel}"
                        else -> "${it.masteryCasts}/${it.goal} casts"
                    }, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                        color = if (it.mastered) BookGold else Parchment.copy(alpha = .82f))
                }
            }
        }
    }
}

@Composable
internal fun SpellDetailHero(
    name: String, pronunciation: String?, journey: SpellJourneyStatus, onBack: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(BookInk)) {
        val illustrationHeight = (maxWidth * 1.10f).coerceIn(335.dp, 485.dp)
        Box(Modifier.fillMaxWidth().height(illustrationHeight).align(Alignment.TopCenter)) {
            SpellIllustration(name, Modifier.matchParentSize(), animate = false, corner = 0.dp, highDefinition = true)
            Box(Modifier.matchParentSize().background(StudyFade))
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = illustrationHeight).padding(horizontal = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Spacer(Modifier.height(184.dp))
            SpellGestureMark(name, Modifier.size(130.dp))
            Text(
                name, Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                fontFamily = FontFamily.Serif, textAlign = TextAlign.Center, color = Parchment
            )
            pronunciation?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center, color = Parchment.copy(alpha = .88f))
            }
            Spacer(Modifier.height(13.dp))
        }
        journey.seal?.let { seal ->
            SpellStateSeal(seal, Modifier.align(Alignment.TopEnd).padding(9.dp), large = true)
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).semantics {
                contentDescription = "Back to Spellbook"
            }
        ) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(Color(0xA0100B18)),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(19.dp)) {
                    val left = Offset(size.width * .27f, center.y)
                    drawLine(Parchment, Offset(size.width * .82f, center.y), left, 1.8.dp.toPx(), StrokeCap.Round)
                    drawLine(Parchment, left, Offset(size.width * .52f, size.height * .25f), 1.8.dp.toPx(), StrokeCap.Round)
                    drawLine(Parchment, left, Offset(size.width * .52f, size.height * .75f), 1.8.dp.toPx(), StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Graphic companion to the written status on the same card/page. The Canvas is decorative:
 * TalkBack reads the existing mastery or unlock text instead of announcing the seal twice.
 */
@Composable
private fun SpellStateSeal(seal: SpellSeal, modifier: Modifier, large: Boolean = false) {
    val mastered = seal == SpellSeal.MASTERED
    val edge = if (mastered) BookGold else Color(0xFFD4C0E2)
    val shape = RoundedCornerShape(50)
    val fill = if (mastered) Color(0xFF322616) else Color(0xFF24192D)
    Box(
        modifier.size(if (large) 42.dp else 34.dp).clip(shape)
            .background(fill).border(1.dp, edge.copy(alpha = .8f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(if (large) 24.dp else 20.dp)) {
            val w = size.width
            val h = size.height
            val line = 1.25.dp.toPx()
            if (mastered) {
                val shield = Path().apply {
                    moveTo(.22f * w, .20f * h)
                    quadraticTo(.50f * w, .23f * h, .50f * w, .12f * h)
                    quadraticTo(.60f * w, .23f * h, .78f * w, .20f * h)
                    lineTo(.78f * w, .50f * h)
                    quadraticTo(.77f * w, .76f * h, .50f * w, .91f * h)
                    quadraticTo(.23f * w, .76f * h, .22f * w, .50f * h)
                    close()
                }
                drawPath(shield, edge, style = Stroke(line))
                drawLine(edge, Offset(.36f * w, .47f * h), Offset(.46f * w, .58f * h), line, StrokeCap.Round)
                drawLine(edge, Offset(.46f * w, .58f * h), Offset(.64f * w, .39f * h), line, StrokeCap.Round)
            } else {
                drawArc(edge, 180f, 180f, false, Offset(.32f * w, .13f * h), Size(.36f * w, .45f * h),
                    style = Stroke(line, cap = StrokeCap.Round))
                drawRoundRect(edge, Offset(.22f * w, .44f * h), Size(.56f * w, .39f * h),
                    CornerRadius(.08f * w), style = Stroke(line))
                drawLine(edge, Offset(.50f * w, .59f * h), Offset(.50f * w, .68f * h), line, StrokeCap.Round)
            }
        }
    }
}

@Composable
internal fun SpellMastery(journey: com.lamontlabs.recaster.spell.SpellJourneyStatus, onStudyMovement: () -> Unit) {
    val count = journey.masteryCasts
    val goal = journey.goal
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Color(0xFF1C1727)).border(1.dp, Parchment.copy(alpha = .13f), shape)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(18.dp)) {
                val inset = 1.dp.toPx()
                drawLine(BookGold, Offset(center.x, inset), Offset(center.x, size.height - inset), 1.15.dp.toPx(), StrokeCap.Round)
                drawLine(BookGold, Offset(inset, center.y), Offset(size.width - inset, center.y), 1.15.dp.toPx(), StrokeCap.Round)
                drawCircle(BookGold, 2.3.dp.toPx(), center)
            }
            Text(if (journey.mastered) "Mastery badge earned" else "Spell mastery",
                style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif, color = Parchment)
        }
        Text(if (journey.unlocked) "$count / $goal successful wand casts"
            else "Locked in the journey · Reach estimated level ${journey.requiredLevel}",
            style = MaterialTheme.typography.bodyMedium, color = Parchment.copy(alpha = .90f))
        if (journey.unlocked) LinearProgressIndicator(
            progress = { count.toFloat() / goal }, modifier = Modifier.fillMaxWidth(),
            color = BookGold, trackColor = Color(0xFF44314D), drawStopIndicator = {}
        )
        Text(journey.difficulty.name.lowercase().replaceFirstChar { it.uppercase() } + " · Reference tier",
            color = Parchment.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onStudyMovement, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Study movement")
        }
    }
}

@Composable
internal fun SpellbookMasthead(onHome: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onHome, modifier = Modifier.align(Alignment.CenterStart).semantics {
                contentDescription = "Home"
            }
        ) {
            Canvas(Modifier.size(19.dp)) {
                val w = size.width
                val stroke = 1.45.dp.toPx()
                fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                    drawLine(BookGold, Offset(x1*w, y1*w), Offset(x2*w, y2*w), stroke, StrokeCap.Round)
                line(0.08f,0.52f,0.5f,0.11f); line(0.5f,0.11f,0.92f,0.52f)
                line(0.2f,0.44f,0.2f,0.89f); line(0.2f,0.89f,0.8f,0.89f)
                line(0.8f,0.89f,0.8f,0.44f)
            }
        }
        Column(Modifier.align(Alignment.Center).padding(horizontal = 49.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MAGIC CASTER", style = MaterialTheme.typography.labelSmall, color = BookGold,
                textAlign = TextAlign.Center, letterSpacing = 2.1.sp)
            Text("Spellbook", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.headlineLarge, color = Parchment, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SpellGestureMark(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val guide = remember(name) { MovementGuideCatalog.forSpell(name) } ?: return
    val asset = guide.imageAsset
    if (guide.origin == MovementGuideOrigin.LICENSED_DIAGRAM && asset != null) {
        val bitmap = remember(context, asset) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                context.assets.open("movement-guides/$asset").use {
                    BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (bitmap != null) Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    } else if (guide.points.size >= 2) {
        // Decorative preview only; full study retains the unverified-suggestion label.
        Canvas(modifier) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val scale = size.minDimension * 0.45f
            val points = guide.points.map { center + Offset(it.x.toFloat() * scale, it.y.toFloat() * scale) }
            points.zipWithNext().forEach { (from, to) ->
                drawLine(Color.White, from, to, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(Color.White, radius = 2.8.dp.toPx(), center = points.first())
        }
    }
}
