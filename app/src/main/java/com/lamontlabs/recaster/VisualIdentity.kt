package com.lamontlabs.recaster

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

internal val NightInk = Color(0xFF0A1124)
internal val SpellIce = Color(0xFFA9E8FF)
internal val SpellSilver = Color(0xFFDFEDFA)
internal val SpellBlueSlate = Color(0xFF142742)
internal val EmberGold = Color(0xFFE7C892)
internal val ReCasterBrass = Color(0xFFDCB478)
internal val Ivory = Color(0xFFF9F0E9)
internal val LilacMist = Color(0xFFCCC6CE)

private fun serif(size: Int, height: Int) = TextStyle(
    fontFamily = ArcaneDisplay, fontWeight = FontWeight.Normal, fontSize = size.sp, lineHeight = height.sp, letterSpacing = .16.sp
)

@Composable
internal fun ReCasterVisualTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ReCasterBrass, onPrimary = Color(0xFF26191B),
            primaryContainer = Color(0xFF4A272B), onPrimaryContainer = Ivory,
            secondary = LilacMist, onSecondary = NightInk,
            secondaryContainer = Color(0xFF382B4B), onSecondaryContainer = Ivory,
            tertiary = EmberGold, background = NightInk, onBackground = Ivory,
            surface = NightInk, onSurface = Ivory,
            surfaceVariant = SpellBlueSlate, onSurfaceVariant = LilacMist,
            surfaceContainer = Color(0xFF111E34), surfaceContainerHigh = SpellBlueSlate,
            outline = Color(0xFFB39D88), outlineVariant = Color(0xFF465064),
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

internal enum class DockMark(val destination: String, val label: String, val artwork: RelicArtwork, val enamel: Color) {
    BOOK("Spells", "Spells", RelicArtwork.GRIMOIRE, Color(0xFF77BBFA)),
    DUEL("Local Duel", "Duel", RelicArtwork.DUEL, Color(0xFFF5AA83)),
    DEVICES("Devices", "Devices", RelicArtwork.DEVICES, Color(0xFF80DED1)),
    WIZARD("Profile", "Wizard", RelicArtwork.WIZARD, Color(0xFFC0A7ED))
}

@Composable
internal fun ArcaneDock(active: String, onPage: (String) -> Unit) {
    val group = when (active) {
        "Casting", "Restore", "Tutorial" -> "Spells"
        "First Cast", "First Cast Demo" -> "Devices"
        "Challenge", "Quick Draw", "Practice Duel", "Wi-Fi Duel" -> "Local Duel"
        "Lighting", "LIFX", "Hue", "TV" -> "Devices"
        "Achievements", "Settings" -> "Profile"
        else -> active
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(
                0f to Color(0xFF192F4E), .4f to Color(0xFF101E36), 1f to Color(0xFF090F22)))
            .border(1.dp, Brush.verticalGradient(0f to Color(0xFF527296), 1f to Color(0xFF263858)),
                RoundedCornerShape(15.dp))
            .selectableGroup().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DockMark.entries.forEach { item ->
            val selected = group == item.destination
            Box(
                Modifier.weight(1f).height(59.dp).clip(RoundedCornerShape(10.dp))
                    .then(if (selected) Modifier.background(Brush.verticalGradient(
                        0f to item.enamel.copy(alpha = .20f), 1f to item.enamel.copy(alpha = .035f))) else Modifier)
                    .selectable(selected, role = Role.Tab, onClick = { onPage(item.destination) })
                    .semantics { contentDescription = item.label },
                contentAlignment = Alignment.Center
            ) {
                RelicIcon(item.artwork, Modifier.size(if (selected) 44.dp else 40.dp)
                    .offset(y = (-1).dp), subdued = !selected)
                if (selected) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    .size(width = 16.dp, height = 2.dp).background(
                        Brush.horizontalGradient(listOf(Color(0xFF548BCE), SpellIce, Color(0xFF548BCE))), CircleShape))
            }
        }
    }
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
    val beast = when (house) {
        WizardHouse.GRYFFINDOR -> RelicArtwork.GRYFFINDOR
        WizardHouse.HUFFLEPUFF -> RelicArtwork.HUFFLEPUFF
        WizardHouse.RAVENCLAW -> RelicArtwork.RAVENCLAW
        WizardHouse.SLYTHERIN -> RelicArtwork.SLYTHERIN
        WizardHouse.NONE -> null
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (beast == null) {
            val mount = RoundedCornerShape(37)
            Box(Modifier.matchParentSize().padding(2.dp).clip(mount)
                .background(Brush.verticalGradient(0f to Color(0xFF473A58), 1f to Color(0xFF211C2B)))
                .border(1.dp, Brush.verticalGradient(0f to tint.copy(alpha = .80f),
                    1f to Color(0xFF66556D)), mount), contentAlignment = Alignment.Center) {
                ReCasterIcon(Insignia.HOUSE, tint, Modifier.size(size * .63f), accent = Ivory)
            }
        } else {
            RelicIcon(beast, Modifier.matchParentSize())
        }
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
                        HouseShield(house, 61.dp)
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
    onHome: () -> Unit, onHouse: () -> Unit, onPatronus: () -> Unit,
    patronusThumbnail: @Composable (Dp) -> Unit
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
                val emblemSize = 72.dp
                Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f).selectable(false, role=Role.Button, onClick=onHouse)
                        .semantics { contentDescription="Choose House" }.padding(vertical=4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        HouseShield(house, emblemSize)
                        Text("HOUSE", style = MaterialTheme.typography.labelSmall, color = tint)
                        Text(houseName, style = MaterialTheme.typography.titleMedium, color = Ivory, textAlign = TextAlign.Center)
                    }
                    Column(Modifier.weight(1f).selectable(false, role=Role.Button, onClick=onPatronus)
                        .semantics { contentDescription="Choose Patronus" }.padding(vertical=4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        patronusThumbnail(emblemSize)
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
                RelicIcon(if (title.contains("box", ignoreCase = true)) RelicArtwork.BOX else RelicArtwork.WAND,
                    Modifier.size(35.dp))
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
