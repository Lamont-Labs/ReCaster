package com.lamontlabs.recaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.*
import kotlinx.coroutines.launch

internal data class CeremonyOption(val id:String,val label:String,val caption:String = "")

@Composable
internal fun CeremonyBackdrop(art:ImageBitmap?, @DrawableRes fallback:Int, modifier:Modifier = Modifier) {
    Box(modifier) {
        if(art==null) Image(painterResource(fallback),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        else Image(art,null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x1A050913), .46f to Color(0x39050812), .76f to Color(0x9A060B15), 1f to Color(0xE8060B15))))
    }
}

@Composable
internal fun CeremonyCarousel(
    options: List<CeremonyOption>,
    selected: String?,
    action: String,
    plate: ImageBitmap? = null,
    onChoose: (String) -> Unit,
    portrait: @Composable (CeremonyOption) -> Unit
) {
    if(options.isEmpty())return
    val start=options.indexOfFirst { it.id==selected }.coerceAtLeast(0)
    val pager=rememberPagerState(initialPage=start) { options.size }
    val scope=rememberCoroutineScope()
    val page=pager.settledPage.coerceIn(options.indices)
    val shape=RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Box(Modifier.fillMaxWidth().height(224.dp).clip(shape)
            .background(Color(0x60111827)).border(1.dp,Color(0x708883A7),shape)) {
            plate?.let { CeremonyBackdrop(it,PaintedScene.PATRONUS.asset,Modifier.matchParentSize()) }
            HorizontalPager(state=pager,modifier=Modifier.matchParentSize()) { i ->
                Box(Modifier.fillMaxSize().padding(horizontal=9.dp,vertical=12.dp),contentAlignment=Alignment.Center) {
                    portrait(options[i])
                }
            }
        }
        Row(Modifier.fillMaxWidth().semantics { liveRegion=LiveRegionMode.Polite },
            verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={scope.launch{pager.scrollToPage(page-1)}},enabled=page>0,
                modifier=Modifier.heightIn(min=48.dp)) { Text("Previous") }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(options[page].label,color=Color(0xFFF9EEE1),style=MaterialTheme.typography.titleLarge,
                    fontFamily=ArcaneDisplay,textAlign=TextAlign.Center)
                Text("${page+1} of ${options.size}",color=Color(0xFFCDC6D9),style=MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick={scope.launch{pager.scrollToPage(page+1)}},enabled=page<options.lastIndex,
                modifier=Modifier.heightIn(min=48.dp)) { Text("Next") }
        }
        if(options[page].caption.isNotBlank()) Text(options[page].caption,color=Color(0xFFE8DDEB),textAlign=TextAlign.Center)
        val chosen=selected==options[page].id
        OutlinedButton(onClick={onChoose(options[page].id)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
            Text(if(chosen) "Selected: ${options[page].label}" else action, textAlign=TextAlign.Center)
        }
    }
}

internal fun ceremonyTitle(name:String)=name.lowercase().replaceFirstChar { it.titlecase() }

internal fun onboardingWandKey(design:WandDesign)="ceremony_wand_"+design.name.lowercase()
