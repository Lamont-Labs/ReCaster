package com.lamontlabs.recaster

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.MovementGuideCatalog
import com.lamontlabs.recaster.spell.MovementGuideOrigin

private val BookInk = Color(0xFF100B18)
private val Parchment = Color(0xFFFFF3DC)
private val BookGold = Color(0xFFE9C77B)
private val ArtFade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.40f to Color.Transparent,
    0.74f to Color(0x660C0812),
    1f to BookInk
)

@Composable
internal fun SpellGalleryTile(
    name: String, onOpen: () -> Unit, modifier: Modifier = Modifier,
    journey: com.lamontlabs.recaster.spell.SpellJourneyStatus? = null
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.heightIn(min = 192.dp)
            .clip(shape).background(BookInk)
            .border(1.dp, BookGold.copy(alpha = if (journey?.mastered == true) .53f else .24f), shape)
            .clickable(role = Role.Button, onClickLabel = "Open spell study", onClick = onOpen)
    ) {
        SpellIllustration(name, Modifier.matchParentSize(), animate = false, corner = 0.dp)
        Box(Modifier.matchParentSize().background(ArtFade))
        CopperCornerwork(BookGold, Modifier.matchParentSize(), if (journey?.mastered == true) .70f else .38f)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SpellGestureMark(name, Modifier.size(52.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                color = Parchment
            )
            journey?.let {
                Text(when {
                    it.mastered -> "Mastered"
                    !it.unlocked -> "Unlocks at level ${it.requiredLevel}"
                    else -> "${it.masteryCasts}/${it.goal} casts"
                }, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    color = if (it.mastered) SignalMood.READY.tint else if (it.unlocked) BookGold else LilacMist)
            }
        }
    }
}

@Composable
internal fun SpellDetailHero(name: String, pronunciation: String?) {
    val reveal = paintedReveal(name)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 340.dp)
            .clip(RoundedCornerShape(14.dp)).background(BookInk)
    ) {
        SpellIllustration(name, Modifier.matchParentSize().paintedCamera(reveal), corner = 0.dp)
        SceneEmbers(Modifier.matchParentSize(), reveal, BookGold)
        Box(Modifier.matchParentSize().background(ArtFade))
        CopperCornerwork(BookGold, Modifier.matchParentSize(), .66f)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(122.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.matchParentSize().background(
                    Brush.radialGradient(listOf(Color(0x9E0C0812), Color.Transparent))
                ))
                SpellGestureMark(name, Modifier.size(112.dp))
            }
            Text(
                name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center, color = Parchment
            )
            pronunciation?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Parchment)
            }
        }
    }
}

@Composable
internal fun SpellMastery(journey: com.lamontlabs.recaster.spell.SpellJourneyStatus, onStudyMovement: () -> Unit) {
    val count = journey.masteryCasts
    val goal = journey.goal
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF23182D)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(if (journey.mastered) "Mastery badge earned" else "Spell mastery",
            style = MaterialTheme.typography.titleMedium, color = BookGold)
        Text(if (journey.unlocked) "$count / $goal successful wand casts"
            else "Locked in the journey · Reach estimated level ${journey.requiredLevel}", color = Parchment)
        Text(journey.difficulty.name.lowercase().replaceFirstChar { it.uppercase() } + " · Reference tier", color = Parchment,
            style = MaterialTheme.typography.bodySmall)
        if (journey.unlocked) LinearProgressIndicator(
            progress = { count.toFloat() / goal }, modifier = Modifier.fillMaxWidth(),
            color = BookGold, trackColor = Color(0xFF44314D), drawStopIndicator = {}
        )
        TextButton(onClick = onStudyMovement, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Study movement")
        }
    }
}

@Composable
internal fun SpellbookCover(unlocked: Int, total: Int, mastered: Int) {
    val shape = RoundedCornerShape(19.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = 145.dp).clip(shape)
        .border(1.dp, BookGold.copy(alpha = .42f), shape)) {
        PaintedBackdrop(PaintedScene.GRIMOIRE, Modifier.matchParentSize(), cinematic = true)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to BookInk.copy(alpha = .98f), .51f to BookInk.copy(alpha = .70f), 1f to Color.Transparent
        )))
        CopperCornerwork(BookGold, Modifier.matchParentSize(), .68f)
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("THE ILLUSTRATED COLLECTION",color=BookGold,style=MaterialTheme.typography.labelSmall)
            Text("Spellbook",Modifier.semantics{heading()},color=Parchment,style=MaterialTheme.typography.headlineLarge)
            Text("$unlocked of $total unlocked · $mastered mastered",color=Ivory,style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun SpellbookMasthead(onHome: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp)) {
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
        Text("MAGIC CASTER", modifier = Modifier.align(Alignment.Center),
            style = MaterialTheme.typography.labelSmall, color = BookGold)
    }
}

@Composable
internal fun SpellStudyMasthead(onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp)) {
        IconButton(
            onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).semantics {
                contentDescription = "Back to Spellbook"
            }
        ) {
            Box(Modifier.size(32.dp).border(1.dp, BookGold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center) {
                Text("‹", color = BookGold, style = MaterialTheme.typography.titleLarge)
            }
        }
        Text("SPELL STUDY", modifier = Modifier.align(Alignment.Center),
            style = MaterialTheme.typography.labelSmall, color = BookGold)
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
