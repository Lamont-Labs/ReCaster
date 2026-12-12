package com.lamontlabs.recaster

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.*

@Composable
internal fun PatronusCeremonyControls(selected: String, onChoose:(String)->Unit, modifier:Modifier=Modifier) {
    val forms=remember {
        val featured=listOf("Deer","Otter","Hare","Wolf","House Cat","Owl","Horse","Swan","Fox")
        featured.mapNotNull(SpiritFormCatalog::find)+SpiritFormCatalog.all.filter{it.name !in featured}
    }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val keyText=query.trim()
    val matching=forms.filter { it.name.contains(keyText,ignoreCase=true) }
    val focus=LocalFocusManager.current
    Column(modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(3.dp)) {
        if(matching.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                Text("No matching forms.",color=Ivory,textAlign=TextAlign.Center)
            }
        } else key(keyText.lowercase()) {
            CeremonyCarousel(matching.map { CeremonyOption(it.name,it.name) },selected,
                "Choose this Patronus",stageHeight=null,onChoose=onChoose,compactNavigation=true,
                modifier=Modifier.weight(1f)) {
                    SpiritFormCatalog.find(it.id)?.let { form ->
                        Box(Modifier.fillMaxSize().padding(horizontal=4.dp,vertical=3.dp),contentAlignment=Alignment.Center) {
                            SpiritFormArtwork(form,Modifier.sizeIn(maxWidth=320.dp,maxHeight=360.dp).fillMaxSize(),
                                animate=false,cutout=true)
                        }
                    }
                }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={
                if(searching){focus.clearFocus();query=""}
                searching=!searching
            },colors=ceremonyTextButtonColors(),modifier=Modifier.weight(1f).heightIn(min=48.dp),
                contentPadding=PaddingValues(horizontal=6.dp,vertical=6.dp)) {
                Text(if(searching)"Hide search" else "Find an animal",fontFamily=ArcaneDisplay,textAlign=TextAlign.Center)
            }
            TextButton(onClick={focus.clearFocus();onChoose("Random")},colors=ceremonyTextButtonColors(),
                modifier=Modifier.weight(1f).heightIn(min=48.dp),
                contentPadding=PaddingValues(horizontal=6.dp,vertical=6.dp)) {
                Text(if(selected=="Random")"Random selected" else "Random Patronus",fontFamily=ArcaneDisplay,textAlign=TextAlign.Center)
            }
        }
        if(searching) OutlinedTextField(value=query,onValueChange={query=it.take(40)},
            label={Text("Search animals",fontFamily=ArcaneDisplay)},singleLine=true,modifier=Modifier.fillMaxWidth(),
            shape=MaterialTheme.shapes.medium,colors=ceremonyFieldColors())
    }
}
