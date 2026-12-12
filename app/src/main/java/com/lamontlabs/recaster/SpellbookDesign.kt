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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.MovementGuideCatalog
import com.lamontlabs.recaster.spell.MovementGuideOrigin
import com.lamontlabs.recaster.spell.SpellJourneyStatus
import com.lamontlabs.recaster.spell.SpellSeal

private val Parchment = Color(0xFFFFF3DC)
private val BookGold = Color(0xFFE9C77B)
/** Both entries in one row share the same type size and title band. */
internal data class SpellGalleryFooter(val titleStyle: TextStyle, val titleHeight: Dp)

@Composable
internal fun measureSpellGalleryFooter(names: List<String>, cardWidth: Dp): SpellGalleryFooter {
    val density = LocalDensity.current
    val measure = rememberTextMeasurer(cacheSize = 12)
    val baseStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = ArcaneDisplay)
    val capacity = with(density) { ((cardWidth - 16.dp).roundToPx() - 1).coerceAtLeast(1) }
    return remember(names, capacity, density, density.fontScale, baseStyle, measure) {
        val bounds = Constraints(maxWidth = capacity)
        val words = names.flatMap { it.split(' ').filter(String::isNotBlank) }
        fun at(size: Int) = baseStyle.copy(fontSize = size.sp, lineHeight = (size + 4).sp)
        val style = (18 downTo 16).map(::at).firstOrNull { candidate ->
            words.all { !measure.measure(it, candidate, maxLines = 1,
                softWrap = false, constraints = bounds).hasVisualOverflow }
        } ?: at(16)
        val h = names.maxOfOrNull { measure.measure(it, style, constraints = bounds).size.height } ?: 0
        // Leave one real pixel for weighted-column rounding on odd-width phone viewports.
        SpellGalleryFooter(style, with(density) { (h + 1).toDp() } + 12.dp)
    }
}

@Composable
internal fun SpellGalleryTile(
    name: String, onOpen: () -> Unit, footer: SpellGalleryFooter, modifier: Modifier = Modifier,
    journey: SpellJourneyStatus? = null
) {
    val pageShape = RoundedCornerShape(4.dp)
    BoxWithConstraints(modifier) {
        val plateHeight = (maxWidth * 1.08f).coerceIn(138.dp, 209.dp)
        val pathSize = (maxWidth * .49f).coerceIn(54.dp, 86.dp)
        Column(
            Modifier.fillMaxWidth().clip(pageShape)
                .background(Brush.horizontalGradient(listOf(Color(0xFF20293B), FolioInk, Color(0xFF151D2C))))
                .border(1.dp, FolioSilver.copy(alpha = .25f), pageShape)
                .clickable(role = Role.Button, onClickLabel = "Open spell study", onClick = onOpen)
                .semantics {
                    journey?.let {
                        stateDescription = when {
                            it.mastered -> "Mastered"
                            !it.unlocked -> "Unlocks at level ${it.requiredLevel}"
                            else -> "${it.masteryCasts} of ${it.goal} successful casts"
                        }
                    }
                }
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().height(plateHeight).clip(RoundedCornerShape(2.dp))) {
                SpellFolioArt(name, Modifier.matchParentSize())
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    .30f to Color.Transparent, .70f to Color(0x6C0C1220), 1f to Color(0xEB0C1220)
                )))
                FolioTooling(Modifier.matchParentSize())
                journey?.seal?.let { seal -> SpellStateSeal(seal, Modifier.align(Alignment.TopEnd).padding(7.dp)) }
                SpellGestureMark(name, Modifier.align(Alignment.BottomCenter).size(pathSize).padding(bottom = 4.dp),
                    ink = FolioIvory)
            }
            FolioRule(Modifier.padding(top = 6.dp).size(46.dp, 5.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = footer.titleHeight)
                .padding(horizontal = 1.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(name, style = footer.titleStyle, textAlign = TextAlign.Center, color = FolioIvory)
            }
        }
    }
}

@Composable
internal fun SpellDetailHero(
    name: String, pronunciation: String?, journey: SpellJourneyStatus, onBack: () -> Unit
) {
    val plateLabel = spellFolioPlate(name)?.second
    val hasGuide = remember(name) { MovementGuideCatalog.forSpell(name) != null }
    val shape = RoundedCornerShape(5.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(shape).background(FolioInk)
        .border(1.dp, FolioSilver.copy(alpha = .29f), shape)) {
        val h = (maxWidth * .79f).coerceIn(230.dp, 363.dp)
        Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(3.dp))) {
                SpellFolioArt(name, Modifier.matchParentSize(), highDefinition = true)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color(0x9F0B1322), .40f to Color.Transparent, 1f to Color(0x9F0A101C)
                )))
                FolioTooling(Modifier.matchParentSize())
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart)
                    .semantics { contentDescription = "Back to Spellbook" }) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(Color(0xD011192B)),
                        contentAlignment = Alignment.Center) {
                        ReCasterIcon(Insignia.BACK, FolioIvory, Modifier.size(22.dp))
                    }
                }
                journey.seal?.let { seal ->
                    SpellStateSeal(seal, Modifier.align(Alignment.TopEnd).padding(9.dp), large = true)
                }
            }
            FolioRule(Modifier.padding(top = 12.dp).size(72.dp, 7.dp))
            Text(plateLabel?.uppercase(java.util.Locale.ROOT) ?: "FIELD NOTES",
                style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp, color = FolioOchre,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
            Text(name, Modifier.semantics { heading() }.padding(horizontal = 9.dp),
                style = MaterialTheme.typography.headlineLarge, fontFamily = ArcaneDisplay,
                textAlign = TextAlign.Center, color = FolioIvory)
            pronunciation?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center, color = FolioSilver)
            }
            if (hasGuide) Row(
                Modifier.fillMaxWidth().padding(top = 9.dp).background(Color(0xFF182338), RoundedCornerShape(3.dp))
                    .border(1.dp, FolioSilver.copy(alpha = .20f), RoundedCornerShape(3.dp)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpellFolioEngraving(name, Modifier.size(width = 42.dp, height = 57.dp))
                Text("Gesture reference", Modifier.weight(1f).padding(horizontal = 7.dp), color = FolioSilver,
                    style = MaterialTheme.typography.labelMedium)
                SpellGestureMark(name, Modifier.size(76.dp), highDefinition = true, ink = FolioIvory)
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
        ReCasterIcon(if (mastered) Insignia.MASTERY else Insignia.LOCK, edge,
            Modifier.size(if (large) 27.dp else 23.dp), accent = Parchment)
    }
}

/** Lazily rendered study begins with these three fixed chapters, in this order. */
internal enum class SpellStudyChapter { ARTWORK, MASTERY, MOVEMENT }

@Composable
internal fun SpellStudyCasting(
    unlocked: Boolean,
    connected: Boolean,
    gripReady: Boolean,
    awaitingResult: Boolean,
    armed: Boolean,
    onConnect: () -> Unit,
    onPractice: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    val status = when {
        !unlocked -> "This spell is locked. You can still study its movement."
        !connected -> "Study the path now, or connect your wand to practice here."
        awaitingResult -> "Reading the cast…"
        gripReady -> "Grip ready. Follow the path, then release."
        armed -> "Practice armed. Hold the wand until its status turns blue."
        else -> "When the wand status turns blue, draw the path in the air."
    }
    val tone = when {
        !unlocked || !connected -> Parchment.copy(alpha = .86f)
        gripReady && !awaitingResult -> Color(0xFFB8DAFF)
        else -> Parchment
    }
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF282031), Color(0xFF17121F))))
            .border(1.dp, BookGold.copy(alpha = .32f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("AT THE WAND", style = MaterialTheme.typography.labelSmall, color = BookGold,
            letterSpacing = 1.7.sp)
        Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = tone, style = MaterialTheme.typography.bodyMedium)
        if (unlocked) OutlinedButton(
            onClick = if (connected) onPractice else onConnect,
            enabled = !connected || (!armed && !gripReady && !awaitingResult),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (connected) "Practice with wand" else "Connect your wand") }
    }
}

@Composable
internal fun SpellMastery(journey: com.lamontlabs.recaster.spell.SpellJourneyStatus, onStudyMovement: () -> Unit) {
    val count = journey.masteryCasts
    val goal = journey.goal
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .arcaneGlass(8.dp, BookGold, emphasis = .72f)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            ReCasterIcon(Insignia.MASTERY, BookGold, Modifier.size(23.dp))
            Text(if (journey.mastered) "Mastery badge earned" else "Spell mastery",
                style = MaterialTheme.typography.titleMedium, fontFamily = ArcaneDisplay, color = Parchment)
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
internal fun SpellbookMasthead(
    level: Int,
    showProgress: Boolean,
    showSearch: Boolean,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onProgress: () -> Unit
) {
    val homeControl: @Composable () -> Unit = {
        IconButton(
            onClick = onHome, modifier = Modifier.semantics {
                contentDescription = "Home"
            }
        ) {
            ReCasterIcon(Insignia.HOME, Parchment, Modifier.size(24.dp))
        }
    }
    val heading: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("THE FIELD GUIDE", style = MaterialTheme.typography.labelSmall, color = FolioOchre,
                textAlign = TextAlign.Center, letterSpacing = 1.45.sp)
            Text("Spellbook", Modifier.semantics { heading() }, fontFamily = ArcaneDisplay,
                style = MaterialTheme.typography.headlineSmall, color = Parchment, textAlign = TextAlign.Center)
        }
    }
    val controls: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!showProgress) IconButton(onClick = onSearch, modifier = Modifier.semantics {
                contentDescription = if (showSearch) "Hide search" else "Search & sort"
            }) {
                ReCasterIcon(if (showSearch) Insignia.CLOSE else Insignia.SEARCH, Parchment, Modifier.size(24.dp))
            }
            IconButton(onClick = onProgress, modifier = Modifier.semantics {
                contentDescription = if (showProgress) "Back to spells" else "Level $level · Mastery"
            }) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(50)).background(Color(0xFF251B31))
                    .border(1.dp, BookGold.copy(alpha = .65f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center) {
                    if (showProgress) ReCasterIcon(Insignia.BACK, Parchment, Modifier.size(19.dp))
                    else Text(level.toString(), color = Parchment, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 62.dp)) {
        if (maxWidth < 320.dp || LocalDensity.current.fontScale >= 1.45f) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    homeControl()
                    controls()
                }
                Box(Modifier.padding(bottom = 3.dp)) { heading() }
            }
        } else {
            Box(Modifier.align(Alignment.CenterStart)) { homeControl() }
            Box(Modifier.align(Alignment.Center).padding(horizontal = 88.dp, vertical = 5.dp)) { heading() }
            Box(Modifier.align(Alignment.CenterEnd)) { controls() }
        }
    }
}

@Composable
internal fun SpellGestureMark(name: String, modifier: Modifier, highDefinition: Boolean = false, ink: Color = Color.White) {
    val context = LocalContext.current
    val guide = remember(name) { MovementGuideCatalog.forSpell(name) } ?: return
    val asset = guide.imageAsset
    if (guide.origin == MovementGuideOrigin.LICENSED_DIAGRAM && asset != null) {
        val bitmap = remember(context, asset, highDefinition) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = if (highDefinition) 1 else 2 }
                context.assets.open("movement-guides/$asset").use {
                    BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (bitmap != null) Image(bitmap, contentDescription = null, modifier = modifier,
            contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(ink))
    } else if (guide.points.size >= 2) {
        // Decorative preview only; full study retains the unverified-suggestion label.
        Canvas(modifier) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val scale = size.minDimension * 0.45f
            val points = guide.points.map { center + Offset(it.x.toFloat() * scale, it.y.toFloat() * scale) }
            points.zipWithNext().forEach { (from, to) ->
                drawLine(ink, from, to, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(ink, radius = 2.8.dp.toPx(), center = points.first())
        }
    }
}
