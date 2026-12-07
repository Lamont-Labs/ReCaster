package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lamontlabs.recaster.spell.WizardHouse

internal val NightInk = Color(0xFF0E121A)
internal val EmberGold = Color(0xFFE7C892)
internal val Ivory = Color(0xFFF9F0E9)
internal val LilacMist = Color(0xFFCCC6CE)

private fun serif(size: Int, height: Int) = TextStyle(
    fontFamily = ArcaneDisplay, fontWeight = FontWeight.SemiBold, fontSize = size.sp, lineHeight = height.sp, letterSpacing = .16.sp
)

@Composable
internal fun ReCasterVisualTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = EmberGold, onPrimary = Color(0xFF281A0D),
            primaryContainer = Color(0xFF362717), onPrimaryContainer = Color(0xFFFFE8BD),
            secondary = LilacMist, onSecondary = NightInk,
            secondaryContainer = Color(0xFF382B4B), onSecondaryContainer = Ivory,
            tertiary = EmberGold, background = NightInk, onBackground = Ivory,
            surface = MoonlitInk, onSurface = Ivory,
            surfaceVariant = Color(0xFF272831), onSurfaceVariant = LilacMist,
            surfaceContainer = Color(0xFF1B1F2A), surfaceContainerHigh = Color(0xFF252833),
            outline = Color(0xFFA09AA7), outlineVariant = Color(0xFF45434D),
            error = Color(0xFFFFB8AD), onError = Color(0xFF480F0A)
        ),
        typography = Typography(
            displayLarge = serif(52, 57), displayMedium = serif(43, 48), displaySmall = serif(37, 42),
            headlineLarge = serif(33, 37), headlineMedium = serif(28, 33), headlineSmall = serif(24, 29),
            titleLarge = serif(21, 26),
            titleMedium = TextStyle(fontFamily = ArcaneReading, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
            titleSmall = TextStyle(fontFamily = ArcaneReading, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
            bodyLarge = TextStyle(fontFamily = ArcaneReading, fontSize = 16.sp, lineHeight = 24.sp),
            bodyMedium = TextStyle(fontFamily = ArcaneReading, fontSize = 14.sp, lineHeight = 21.sp),
            bodySmall = TextStyle(fontFamily = ArcaneReading, fontSize = 12.sp, lineHeight = 18.sp),
            labelSmall = TextStyle(fontFamily = ArcaneReading, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.45.sp),
            labelMedium = TextStyle(fontFamily = ArcaneReading, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.55.sp),
            labelLarge = TextStyle(fontFamily = ArcaneReading, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(5.dp), small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(26.dp)
        ),
        content = content
    )
}

internal enum class PaintedScene(val asset: Int) {
    WELCOME(R.drawable.recaster_welcome), SHOP(R.drawable.recaster_shop), WAND(R.drawable.recaster_wand),
    DUEL(R.drawable.recaster_duel), PATRONUS(R.drawable.recaster_patronus), DEVICES(R.drawable.recaster_devices),
    GRYFFINDOR(R.drawable.recaster_gryffindor), HUFFLEPUFF(R.drawable.recaster_hufflepuff),
    RAVENCLAW(R.drawable.recaster_ravenclaw), SLYTHERIN(R.drawable.recaster_slytherin),
    SHOP_DETAIL(R.drawable.recaster_shop_detail), GRIMOIRE(R.drawable.recaster_grimoire)
}

@Composable
internal fun PaintedBackdrop(
    scene: PaintedScene, modifier: Modifier, scale: ContentScale = ContentScale.Crop,
    cinematic: Boolean = false
) {
    val reveal = paintedReveal(scene, enabled = cinematic)
    Box(modifier) {
        Image(painterResource(scene.asset), null, Modifier.matchParentSize().paintedCamera(reveal), contentScale = scale)
        if (cinematic) SceneEmbers(Modifier.matchParentSize(), reveal, EmberGold)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to NightInk.copy(alpha = 0.15f),
            0.52f to Color.Transparent,
            1f to NightInk
        )))
    }
}

@Composable
internal fun PaintedTitle(
    scene: PaintedScene,
    eyebrow: String,
    title: String,
    caption: String? = null,
    height: Dp = 244.dp
) {
    val frame = RoundedCornerShape(19.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = height).clip(frame).border(1.dp, EmberGold.copy(alpha = .25f), frame)) {
        PaintedBackdrop(scene, Modifier.matchParentSize(), cinematic = true)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            .25f to Color.Transparent, .72f to NightInk.copy(alpha = .49f), 1f to NightInk
        )))
        CopperCornerwork(EmberGold, Modifier.matchParentSize(), accent = .54f)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(eyebrow, style = MaterialTheme.typography.labelMedium, color = EmberGold, textAlign = TextAlign.Center)
            Text(title, Modifier.semantics { heading() },
                style = if (LocalDensity.current.fontScale >= 1.35f) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                color = Ivory, textAlign = TextAlign.Center)
            caption?.let { Text(it, color = LilacMist, textAlign = TextAlign.Center) }
        }
    }
}

internal enum class DockMark(val destination: String, val label: String) {
    BOOK("Spells", "Spells"), DUEL("Local Duel", "Duel"), DEVICES("Devices", "Devices"), WIZARD("Profile", "Wizard")
}

@Composable
internal fun ArcaneDock(active: String, onPage: (String) -> Unit) {
    val group = when (active) {
        "Casting", "Restore", "Tutorial" -> "Spells"
        "Challenge", "Quick Draw", "Practice Duel", "Wi-Fi Duel" -> "Local Duel"
        "Lighting", "LIFX", "Hue", "TV" -> "Devices"
        "Achievements", "Settings" -> "Profile"
        else -> active
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(13.dp)).background(Color(0xFF141923))
            .border(1.dp, Color(0xFF393944), RoundedCornerShape(13.dp))
            .selectableGroup().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DockMark.entries.forEach { item ->
            val selected = group == item.destination
            Box(
                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(10.dp))
                    .then(if (selected) Modifier.background(Brush.verticalGradient(
                        0f to Color(0xFF322D2E), 1f to Color(0xFF25252D))) else Modifier)
                    .selectable(selected, role = Role.Tab, onClick = { onPage(item.destination) })
                    .semantics { contentDescription = item.label },
                contentAlignment = Alignment.Center
            ) {
                ArcaneDockGlyph(item, Modifier.size(23.dp), if (selected) EmberGold else LilacMist)
                if (selected) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    .size(width = 12.dp, height = 2.dp).background(EmberGold, CircleShape))
            }
        }
    }
}

@Composable
private fun ArcaneDockGlyph(icon: DockMark, modifier: Modifier, tint: Color) {
    Canvas(modifier) {
        val w = size.width
        fun p(x: Float, y: Float) = Offset(x * w, y * w)
        val stroke = 1.45.dp.toPx()
        fun line(x: Float, y: Float, x2: Float, y2: Float) = drawLine(tint, p(x, y), p(x2, y2), stroke, StrokeCap.Round)
        fun ring(x: Float, y: Float, r: Float) = drawCircle(tint, r * w, p(x, y), style = Stroke(stroke))
        when (icon) {
            DockMark.BOOK -> {
                val book = Path().apply {
                    moveTo(0.5f*w,0.32f*w); quadraticBezierTo(0.30f*w,0.10f*w,0.10f*w,0.24f*w)
                    lineTo(0.10f*w,0.77f*w); quadraticBezierTo(0.32f*w,0.65f*w,0.5f*w,0.85f*w)
                    quadraticBezierTo(0.69f*w,0.65f*w,0.90f*w,0.77f*w); lineTo(0.90f*w,0.24f*w)
                    quadraticBezierTo(0.70f*w,0.10f*w,0.5f*w,0.32f*w)
                }
                drawPath(book, tint, style = Stroke(stroke)); line(0.50f,0.34f,0.50f,0.83f)
                line(0.22f,0.43f,0.39f,0.44f); line(0.62f,0.44f,0.78f,0.43f)
            }
            DockMark.DUEL -> {
                ring(0.30f,0.28f,0.13f); ring(0.71f,0.28f,0.13f)
                drawArc(tint, 192f, 156f, false, p(0.08f,0.53f), Size(0.44f*w,0.57f*w), style = Stroke(stroke))
                drawArc(tint, 192f, 156f, false, p(0.49f,0.53f), Size(0.44f*w,0.57f*w), style = Stroke(stroke))
            }
            DockMark.DEVICES -> {
                ring(0.50f,0.42f,0.24f)
                line(0.39f,0.64f,0.39f,0.78f); line(0.61f,0.64f,0.61f,0.78f); line(0.39f,0.78f,0.61f,0.78f)
                line(0.43f,0.88f,0.57f,0.88f); line(0.50f,0.04f,0.50f,0.12f)
                line(0.15f,0.18f,0.21f,0.24f); line(0.85f,0.18f,0.79f,0.24f)
            }
            DockMark.WIZARD -> {
                drawPath(shield(w), tint, style = Stroke(stroke))
                ring(0.50f,0.41f,0.10f); line(0.38f,0.62f,0.62f,0.62f)
            }
        }
    }
}

private fun shield(w: Float) = Path().apply {
    moveTo(0.5f*w,0.08f*w); lineTo(0.86f*w,0.23f*w); lineTo(0.79f*w,0.62f*w)
    quadraticBezierTo(0.71f*w,0.80f*w,0.5f*w,0.93f*w)
    quadraticBezierTo(0.29f*w,0.80f*w,0.21f*w,0.62f*w); lineTo(0.14f*w,0.23f*w); close()
}

internal fun houseAccent(house: WizardHouse): Color = when (house.name) {
    "GRYFFINDOR" -> Color(0xFFF18D72)
    "HUFFLEPUFF" -> Color(0xFFE9B957)
    "RAVENCLAW" -> Color(0xFF84B7F1)
    "SLYTHERIN" -> Color(0xFF73CAA1)
    else -> Color(0xFFBDA2E3)
}

@Composable
internal fun HouseShield(house: WizardHouse, size: Dp = 42.dp) {
    val tint = houseAccent(house)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawPath(shield(this.size.width), tint.copy(alpha = 0.15f))
            drawPath(shield(this.size.width), tint, style = Stroke(1.7.dp.toPx()))
        }
        Text(if (house == WizardHouse.NONE) "·" else house.name.take(1), color = tint,
            fontFamily = ArcaneDisplay, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun HouseChoices(selected: WizardHouse, onHouse: (WizardHouse) -> Unit) {
    val houses = WizardHouse.entries.filter { it != WizardHouse.NONE }
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        houses.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { house ->
                    val chosen = selected == house
                    val tint = houseAccent(house)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = if (chosen) 0.19f else 0.06f))
                            .border(1.dp, tint.copy(alpha = if (chosen) 0.9f else 0.32f), RoundedCornerShape(10.dp))
                            .selectable(chosen, role = Role.RadioButton, onClick = { onHouse(house) })
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        HouseShield(house)
                        Text(house.name.lowercase().replaceFirstChar { it.uppercase() }, color = Ivory, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        TextButton(onClick = { onHouse(WizardHouse.NONE) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("No House")
        }
    }
}

@Composable
internal fun WizardPortrait(
    name: String, house: WizardHouse, patronus: String, wand: String, level: Int,
    points: Int, pointsInLevel: Int, levelSize: Int, badges: Int, onSettings: () -> Unit,
    onHome: () -> Unit, onHouse: () -> Unit, onPatronus: () -> Unit
) {
    val tint = houseAccent(house)
    val portrait = when (house) {
        WizardHouse.GRYFFINDOR -> PaintedScene.GRYFFINDOR
        WizardHouse.HUFFLEPUFF -> PaintedScene.HUFFLEPUFF
        WizardHouse.RAVENCLAW -> PaintedScene.RAVENCLAW
        WizardHouse.SLYTHERIN -> PaintedScene.SLYTHERIN
        WizardHouse.NONE -> PaintedScene.WAND
    }
    val shape = RoundedCornerShape(10.dp)
    val houseName = house.takeUnless { it == WizardHouse.NONE }
        ?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Not chosen"
    val userName = name.ifBlank { "Wizard" }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().clip(shape).background(NightInk)) {
            PaintedBackdrop(portrait, Modifier.matchParentSize(), cinematic = true)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to NightInk.copy(alpha = .74f), .37f to NightInk.copy(alpha = .16f),
                .52f to Color.Transparent, .73f to NightInk.copy(alpha = .19f), 1f to NightInk
            )))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onHome) { Text("Home", color = Ivory) }
                    TextButton(onClick = onSettings) { Text("Settings", color = Ivory) }
                }
                Text(userName, Modifier.semantics { heading() },fontFamily=ArcaneDisplay,
                    style = MaterialTheme.typography.headlineLarge, color = Ivory, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(tint.copy(alpha = .25f))
                        .border(1.dp, tint, CircleShape), contentAlignment = Alignment.Center) {
                        Text(level.toString(), color = Ivory, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { contentDescription = "Level $level" })
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        LinearProgressIndicator(
                            progress = { (pointsInLevel.toFloat() / levelSize.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(), color = tint,
                            trackColor = Color(0xFF46394E), drawStopIndicator = {}
                        )
                        Text("$pointsInLevel / $levelSize toward next level", color = Ivory,
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(162.dp))
                Text(wand.ifBlank { "Your Wand" }, style = MaterialTheme.typography.headlineMedium,
                    color = Ivory, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f).selectable(false, role=Role.Button, onClick=onHouse)
                        .semantics { contentDescription="Choose House" }.padding(vertical=4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        HouseShield(house, 37.dp)
                        Text("HOUSE", style = MaterialTheme.typography.labelSmall, color = tint)
                        Text(houseName, style = MaterialTheme.typography.titleMedium, color = Ivory, textAlign = TextAlign.Center)
                    }
                    Column(Modifier.weight(1f).selectable(false, role=Role.Button, onClick=onPatronus)
                        .semantics { contentDescription="Choose Patronus" }.padding(vertical=4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(37.dp)) {
                            drawCircle(tint.copy(alpha = .18f), radius = size.minDimension * .43f)
                            val d = size.minDimension * .25f
                            drawLine(Ivory, center.copy(x = center.x - d), center.copy(x = center.x + d), 1.dp.toPx())
                            drawLine(Ivory, center.copy(y = center.y - d), center.copy(y = center.y + d), 1.dp.toPx())
                            drawCircle(Ivory, 2.dp.toPx())
                        }
                        Text("PATRONUS", style = MaterialTheme.typography.labelSmall, color = tint)
                        Text(patronus.ifBlank { "Not chosen" }, style = MaterialTheme.typography.titleMedium,
                            color = Ivory, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        Text("$points XP · $badges mastery badges", color = LilacMist,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 6.dp))
    }
}

@Composable
internal fun DeviceSummary(title: String, connected: Boolean, battery: Int?, status: String) {
    val accent = if (connected) Color(0xFF94D9B9) else LilacMist
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(0.dp),
        border = null
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(accent.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(21.dp)) {
                    val stroke = 1.45.dp.toPx()
                    val w = size.width
                    fun p(x: Float,y: Float) = Offset(x*w,y*w)
                    fun ln(x: Float,y: Float,x2: Float,y2: Float) =
                        drawLine(accent,p(x,y),p(x2,y2),stroke,StrokeCap.Round)
                    if (title.contains("box",ignoreCase=true)) {
                        drawRoundRect(accent,topLeft=p(.10f,.32f),size=Size(w*.8f,w*.48f),
                            cornerRadius=androidx.compose.ui.geometry.CornerRadius(w*.08f),style=Stroke(stroke))
                        ln(.12f,.51f,.88f,.51f);ln(.44f,.57f,.56f,.57f)
                    } else {
                        ln(.14f,.86f,.62f,.38f);ln(.66f,.12f,.66f,.35f);ln(.54f,.235f,.78f,.235f)
                        ln(.81f,.36f,.88f,.43f)
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Ivory)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(5.dp).background(accent, CircleShape))
                    Text(if (connected) "Connected" else "Not connected", color = accent,
                        style = MaterialTheme.typography.labelMedium)
                }
                if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = LilacMist)
            }
            if (battery != null) {
                val level = battery.coerceIn(0,100)
                Column(Modifier.widthIn(min = 38.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$level%", color = if (level <= 15) SignalMood.NOTICE.tint else accent,
                        style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(progress = { level / 100f }, modifier = Modifier.width(33.dp), color = accent)
                }
            }
        }
    }
}

@Composable
internal fun DuoScoreboard(one: Int, two: Int, completed: Int, maxRounds: Int) {
    val left = Color(0xFFFFC59E)
    val right = Color(0xFFB9C8FF)
    EditionSurface {
        EditionDivider("ROUNDS $completed / $maxRounds")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditionStat("PLAYER 1", one.toString(), left, Modifier.weight(1f))
            Text("VS", style = MaterialTheme.typography.labelSmall, color = LilacMist)
            EditionStat("PLAYER 2", two.toString(), right, Modifier.weight(1f))
        }
    }
}
