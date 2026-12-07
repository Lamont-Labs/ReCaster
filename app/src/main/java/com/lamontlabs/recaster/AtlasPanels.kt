package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val AtlasBlue = MoonlitBlue
private val AtlasRule = Color(0xFF544565)

internal enum class AtlasDeviceTab(val label: String, val glyph: Insignia) {
    WAND("Wand", Insignia.WAND), LIGHTS("Lights", Insignia.LIGHT),
    SPEAKERS("Speakers", Insignia.SPEAKER), TV("TV", Insignia.TV)
}

@Composable
internal fun AtlasHeading(title: String, eyebrow: String, detail: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, Modifier.semantics { heading() }, fontFamily = ArcaneDisplay,
            style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, color = Ivory)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(eyebrow, color = AtlasBlue, style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.sp, textAlign = TextAlign.Center)
        }
        detail?.let { Text(it, color = LilacMist, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
    }
}

@Composable
internal fun AtlasPrimary(label: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    ArcaneCommandButton(label, onClick, enabled, modifier)
}

@Composable
internal fun AtlasCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.fillMaxWidth().clip(shape).arcaneGlass(14.dp, MoonlitBlue, emphasis = .76f).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
internal fun AtlasDeviceTabs(selected: AtlasDeviceTab, onSelect: (AtlasDeviceTab) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        AtlasDeviceTab.entries.forEach { tab ->
            val active = tab == selected
            val ink = if (active) EmberGold else LilacMist
            Column(Modifier.weight(1f).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                .then(if (active) Modifier.background(Color(0xFF252631)) else Modifier)
                .selectable(active, role = Role.Tab, onClick = { onSelect(tab) }).padding(top = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                ReCasterIcon(tab.glyph, ink, Modifier.size(27.dp), accent = if (active) Ivory else AtlasBlue)
                Text(tab.label, color = ink, style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 5.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(if (active) AtlasBlue else AtlasRule.copy(alpha = .38f)))
            }
        }
    }
}

@Composable
internal fun AtlasProvider(title: String, hint: String, count: Int, onClick: () -> Unit) {
    AtlasCard(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(AtlasBlue.copy(alpha = .12f)),
                contentAlignment = Alignment.Center) {
                ReCasterIcon(if (title.contains("Hue")) Insignia.BRIDGE else Insignia.LIGHT,
                    AtlasBlue, Modifier.size(25.dp), accent = Ivory)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Ivory, style = MaterialTheme.typography.titleMedium)
                Text(hint, color = LilacMist, style = MaterialTheme.typography.bodySmall)
            }
            if (count > 0) Text(count.toString(), color = AtlasBlue, style = MaterialTheme.typography.labelLarge)
            ReCasterIcon(Insignia.NEXT, AtlasBlue, Modifier.size(19.dp))
        }
    }
}

@Composable
internal fun AtlasBridgeGlyph() {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF242A3A))
            .semantics { contentDescription = "Hue Bridge center link button" }, contentAlignment = Alignment.Center) {
            ReCasterIcon(Insignia.BRIDGE, AtlasBlue, Modifier.size(69.dp), accent = Ivory)
        }
    }
}

@Composable
internal fun AtlasCountdown(seconds: Long) {
    Box(Modifier.fillMaxWidth().height(162.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(120.dp)) {
            drawCircle(AtlasBlue.copy(alpha=.12f),style=Stroke(14.dp.toPx()))
            drawCircle(AtlasBlue.copy(alpha=.65f),radius=size.minDimension*.46f,style=Stroke(1.5.dp.toPx()))
            drawArc(AtlasBlue,-86f,235f,false,topLeft=Offset(size.width*.08f,size.height*.08f),
                size=Size(size.width*.84f,size.height*.84f),style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round))
        }
        Text(seconds.coerceAtLeast(1).toString(),color=Ivory,fontFamily=ArcaneDisplay,
            style=MaterialTheme.typography.displayLarge)
    }
}

@Composable
internal fun AtlasDuelScores(host: Int, guest: Int, label: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(label, color=LilacMist, style=MaterialTheme.typography.labelSmall, letterSpacing=1.2.sp)
        Row(Modifier.widthIn(max=204.dp).fillMaxWidth(.72f).clip(RoundedCornerShape(28.dp))
            .semantics { contentDescription = "Host $host, challenger $guest" }) {
            for ((score,color) in listOf(host to Color(0xFFF2B955),guest to Color(0xFFED897D))) {
                Box(Modifier.weight(1f).background(color).padding(vertical=7.dp),contentAlignment=Alignment.Center) {
                    Text(score.toString(), fontFamily=ArcaneDisplay,style=MaterialTheme.typography.headlineSmall,
                        color=Color(0xFF221228))
                }
            }
        }
    }
}

@Composable
internal fun AtlasDuelCup(won: Boolean) {
    val ink=if(won) Color(0xFFECAE75) else AtlasBlue
    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment=Alignment.Center) {
        Box(Modifier.size(104.dp).clip(CircleShape).background(ink.copy(alpha=.10f))
            .border(1.dp,ink.copy(alpha=.55f),CircleShape),contentAlignment=Alignment.Center) {
            ReCasterIcon(Insignia.TROPHY,ink,Modifier.size(66.dp),accent=Ivory)
        }
    }
}

@Composable
internal fun AtlasPatronusPicker(
    search: String, onQuery: (String) -> Unit,
    candidate: com.lamontlabs.recaster.spell.SpiritForm?,
    onPick: (com.lamontlabs.recaster.spell.SpiritForm) -> Unit,
    onBack: () -> Unit, onDismiss: () -> Unit,
    onConfirm: (com.lamontlabs.recaster.spell.SpiritForm) -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest=onDismiss,
        properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxWidth(.94f).padding(vertical=14.dp),shape=RoundedCornerShape(20.dp),
            color=MoonlitInk) {
            BoxWithConstraints(Modifier.fillMaxWidth().arcaneGlass(20.dp, MoonlitBlue).padding(14.dp)) {
                val focusManager=androidx.compose.ui.platform.LocalFocusManager.current
                val fontScale=androidx.compose.ui.platform.LocalDensity.current.fontScale
                val columns=when {
                    fontScale>=1.8f && maxWidth<360.dp -> 1
                    maxWidth<320.dp || fontScale>=1.35f -> 2
                    else -> 3
                }
                val tileHeight=if(maxHeight<480.dp || fontScale>=1.35f) 76.dp else 96.dp
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(candidate==null) {
                        AtlasHeading("Choose your Patronus","WIZARD PROFILE")
                        OutlinedTextField(search,onQuery,label={Text("Find an animal")},singleLine=true,
                            shape=RoundedCornerShape(12.dp), modifier=Modifier.fillMaxWidth(),
                            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(
                                imeAction=androidx.compose.ui.text.input.ImeAction.Search),
                            keyboardActions=androidx.compose.foundation.text.KeyboardActions(
                                onSearch={focusManager.clearFocus()}),
                            trailingIcon=if(search.isEmpty()) null else ({
                                IconButton(onClick={onQuery("")},
                                    modifier=Modifier.semantics {contentDescription="Clear search"}) {
                                    ReCasterIcon(Insignia.CLOSE, LilacMist, Modifier.size(22.dp))
                                }
                            }))
                        val choices=com.lamontlabs.recaster.spell.SpiritFormCatalog.all
                            .filter{it.name.contains(search.trim(),ignoreCase=true)}
                        if(choices.isEmpty()) Text("No animals match this search.",color=LilacMist)
                        // Measure the search and Close button first; only the grid may use
                        // the remaining height on short displays or with the keyboard open.
                        androidx.compose.foundation.lazy.LazyColumn(
                            Modifier.weight(1f,fill=false).fillMaxWidth().heightIn(max=352.dp),
                            verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            items((choices.size+columns-1)/columns) { row->
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                    repeat(columns){ slot->
                                        val form=choices.getOrNull(row*columns+slot)
                                        if(form==null) Spacer(Modifier.weight(1f))
                                        else Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                            .arcaneGlass(12.dp, MoonlitBlue, emphasis = .64f).clickable(role=Role.Button){
                                                focusManager.clearFocus()
                                                onPick(form)
                                            }.padding(horizontal=4.dp,vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                            SpiritFormArtwork(form,Modifier.fillMaxWidth().height(tileHeight),animate=false)
                                            Text(form.name,style=MaterialTheme.typography.labelMedium,color=Ivory,
                                                textAlign=TextAlign.Center,modifier=Modifier.padding(horizontal=4.dp,vertical=5.dp))
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(onClick=onDismiss,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Close")}
                    } else {
                        AtlasHeading(candidate.name,"PATRONUS PREVIEW")
                        SpiritFormArtwork(candidate,Modifier.fillMaxWidth().height(232.dp).weight(1f,fill=false))
                        AtlasPrimary("Choose this Patronus",onClick={onConfirm(candidate)},modifier=Modifier.fillMaxWidth())
                        OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                            Text("Choose a different Patronus",textAlign=TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AtlasDuelHero() {
    val frame = RoundedCornerShape(10.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(frame)
        .border(1.dp, Color(0xFF57504D), frame)) {
        Box(Modifier.fillMaxWidth().heightIn(min = (maxWidth * .69f).coerceIn(200.dp, 330.dp))) {
            Image(painterResource(R.drawable.recaster_duel_hall), null, Modifier.matchParentSize(), contentScale=ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                .37f to Color.Transparent, .74f to Color(0x770A1217), 1f to Color(0xF7091016)
            )))
            Column(Modifier.align(Alignment.BottomStart).padding(horizontal=19.dp, vertical=17.dp),
                verticalArrangement=Arrangement.spacedBy(3.dp)) {
                RitualFolioRule(EmberGold, Modifier.size(47.dp, 7.dp))
                Text("Duelling Club",Modifier.semantics {heading()},color=Ivory,fontFamily=ArcaneDisplay,
                    style=MaterialTheme.typography.displaySmall)
            }
        }
    }
}

@Composable
internal fun DuelLobbyAction(label: String, detail: String, expanded: Boolean? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(6.dp))
        .then(if(expanded==null) Modifier else Modifier.semantics {
            stateDescription=if(expanded) "Expanded" else "Collapsed"
        }).clickable(role=Role.Button,onClick=onClick).padding(horizontal=4.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)) {
            Text(label,style=MaterialTheme.typography.titleMedium,color=Ivory)
            Text(detail,style=MaterialTheme.typography.bodySmall,color=LilacMist)
        }
        ReCasterIcon(when (expanded) { true -> Insignia.REMOVE; false -> Insignia.ADD; null -> Insignia.NEXT },
            EmberGold, Modifier.size(21.dp))
    }
}

@Composable
internal fun JournalMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical=5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(value,fontFamily=ArcaneDisplay,style=MaterialTheme.typography.headlineLarge,
            fontWeight=FontWeight.SemiBold,color=Ivory)
        Text(label,style=MaterialTheme.typography.labelMedium,color=LilacMist)
    }
}

@Composable
internal fun WandSetupPanel(content: @Composable ColumnScope.() -> Unit) {
    val frame = RoundedCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().clip(frame).background(Color(0xFF1A202A))
        .border(1.dp,Color(0xFF41434D),frame)) {
        Box(Modifier.fillMaxWidth().height(112.dp)) {
            Image(painterResource(R.drawable.recaster_devices),null,Modifier.matchParentSize(),
                contentScale=ContentScale.Crop,alignment=Alignment.Center)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                .37f to Color.Transparent,1f to Color(0xFF1A202A))))
        }
        Column(Modifier.fillMaxWidth().padding(start=15.dp,end=15.dp,bottom=14.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
    }
}
