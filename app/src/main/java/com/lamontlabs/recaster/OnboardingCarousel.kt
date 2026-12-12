package com.lamontlabs.recaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.*
import kotlinx.coroutines.launch

private val CeremonyGold=Color(0xFFECC683)
internal data class CeremonyOption(val id:String,val label:String,val caption:String = "")
internal data class CeremonyStageMetrics(val wandHeight:Int,val crestHeight:Int,val hatHeight:Int,val spiritHeight:Int)
internal fun ceremonyStageMetrics(heightDp:Int):CeremonyStageMetrics =
    if(heightDp<650) CeremonyStageMetrics(306,156,112,204) else CeremonyStageMetrics(348,176,126,224)

@Composable
internal fun CeremonyBackdrop(art:ImageBitmap?, @DrawableRes fallback:Int, modifier:Modifier = Modifier, quiet:Boolean=false) {
    Box(modifier) {
        val backdrop=Modifier.matchParentSize().then(if(quiet) Modifier.blur(5.dp,BlurredEdgeTreatment.Rectangle) else Modifier)
        if(art==null) Image(painterResource(fallback),null,backdrop,contentScale=ContentScale.Crop)
        else Image(art,null,backdrop,contentScale=ContentScale.Crop)
        val wash=if(quiet) Brush.verticalGradient(
            0f to Color(0xC006101A), .28f to Color(0xA507111C), .57f to Color(0x90070F1A), .79f to Color(0xDF06101A), 1f to Color(0xF8061019))
        else Brush.verticalGradient(
            0f to Color(0x73050913), .24f to Color(0x33050913), .47f to Color(0x23050812), .68f to Color(0x9E060B15), 1f to Color(0xF2060B15))
        Box(Modifier.matchParentSize().background(wash))
    }
}

@Composable
internal fun CeremonyHeader(step:Int,title:String,subtitle:String?) {
    Column(Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("THE WIZARD’S JOURNEY · $step OF 3",Modifier.fillMaxWidth(),
            style=MaterialTheme.typography.labelMedium,color=CeremonyGold,textAlign=TextAlign.Center)
        Text(title,Modifier.fillMaxWidth().semantics { heading() },style=MaterialTheme.typography.headlineLarge,
            fontFamily=ArcaneDisplay,color=Color(0xFFFFF3DE),textAlign=TextAlign.Center)
        if(subtitle!=null) Text(subtitle,Modifier.fillMaxWidth().padding(horizontal=8.dp),
            style=MaterialTheme.typography.titleLarge,fontFamily=ArcaneDisplay,color=CeremonyGold,textAlign=TextAlign.Center)
    }
}

@Composable
internal fun CeremonyFooter(onBack:()->Unit,onContinue:()->Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x11061019),Color(0xDE061019))))
            .padding(horizontal=6.dp,vertical=3.dp)
    ){
        val rail=(maxWidth*.22f).coerceAtMost(78.dp)
        TextButton(onClick=onBack,modifier=Modifier.align(Alignment.CenterStart).width(rail).heightIn(min=48.dp),
            contentPadding=PaddingValues(horizontal=1.dp)) { Text("Back",textAlign=TextAlign.Center) }
        Button(onClick=onContinue,
            modifier=Modifier.align(Alignment.Center).padding(horizontal=rail).fillMaxWidth().heightIn(min=48.dp),
            contentPadding=PaddingValues(horizontal=5.dp,vertical=10.dp)) { Text("Continue",textAlign=TextAlign.Center) }
    }
}

@Composable
internal fun CeremonyCarousel(
    options: List<CeremonyOption>,
    selected: String?,
    action: String,
    stageHeight: Dp,
    onChoose: (String) -> Unit,
    portrait: @Composable (CeremonyOption) -> Unit
) {
    if(options.isEmpty())return
    val start=options.indexOfFirst { it.id==selected }.coerceAtLeast(0)
    val pager=rememberPagerState(initialPage=start) { options.size }
    val scope=rememberCoroutineScope()
    val page=pager.settledPage.coerceIn(options.indices)
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(7.dp)) {
        HorizontalPager(state=pager,modifier=Modifier.fillMaxWidth().height(stageHeight)) { i ->
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                portrait(options[i])
            }
        }
        Row(Modifier.fillMaxWidth().semantics { liveRegion=LiveRegionMode.Polite },
            verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={scope.launch{pager.animateScrollToPage(page-1)}},enabled=page>0,
                modifier=Modifier.weight(1f).heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=0.dp,vertical=8.dp)) {
                Text("Previous",textAlign=TextAlign.Center)
            }
            Column(Modifier.weight(2f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(options[page].label,color=Color(0xFFF9EEE1),style=MaterialTheme.typography.titleLarge,
                    fontFamily=ArcaneDisplay,textAlign=TextAlign.Center)
                Text("${page+1} of ${options.size}",color=Color(0xFFCDC6D9),style=MaterialTheme.typography.labelMedium,textAlign=TextAlign.Center)
            }
            TextButton(onClick={scope.launch{pager.animateScrollToPage(page+1)}},enabled=page<options.lastIndex,
                modifier=Modifier.weight(1f).heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=0.dp,vertical=8.dp)) {
                Text("Next",textAlign=TextAlign.Center)
            }
        }
        if(options[page].caption.isNotBlank()) Text(options[page].caption,Modifier.fillMaxWidth(),color=Color(0xFFE8DDEB),textAlign=TextAlign.Center)
        val chosen=selected==options[page].id
        OutlinedButton(onClick={onChoose(options[page].id)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
            Text(if(chosen) "Selected: ${options[page].label}" else action, textAlign=TextAlign.Center)
        }
    }
}

internal fun ceremonyTitle(name:String)=name.lowercase().replaceFirstChar { it.titlecase() }

internal fun onboardingWandKey(design:WandDesign)="ceremony_wand_"+design.name.lowercase()

/** Measured outlines on the four original 1080 × 720 launch photographs.
 * Keeping the outline in the renderer preserves the actual finish and handle of each wand.
 */
internal fun ceremonyWandContour(design: WandDesign): List<Pair<Int,Int>> {
    val band = when(design) {
        WandDesign.DEFIANT -> listOf(69 to 82, 84 to 75, 121 to 68, 198 to 59, 278 to 48, 312 to 50, 350 to 57,
            477 to 57, 619 to 57, 751 to 57, 875 to 57, 884 to 62, 886 to 69, 879 to 74, 837 to 74,
            771 to 75, 714 to 69, 616 to 68, 476 to 68, 339 to 79, 281 to 73, 171 to 87, 136 to 105, 99 to 103, 78 to 94)
        WandDesign.HEROIC -> listOf(68 to 65, 77 to 55, 97 to 52, 143 to 53, 197 to 48, 230 to 52, 322 to 52,
            349 to 43, 371 to 44, 399 to 50, 430 to 54, 478 to 57, 598 to 57, 614 to 55, 630 to 59,
            867 to 58, 880 to 60, 886 to 66, 880 to 73, 631 to 74, 614 to 77, 597 to 74, 436 to 79,
            394 to 85, 373 to 94, 353 to 91, 324 to 86, 219 to 87, 96 to 89, 76 to 84, 69 to 75)
        WandDesign.HONOURABLE -> listOf(70 to 66, 76 to 49, 92 to 47, 191 to 49, 279 to 48, 307 to 45,
            326 to 39, 348 to 49, 393 to 54, 477 to 54, 629 to 55, 815 to 56, 875 to 56, 881 to 62,
            875 to 71, 815 to 70, 629 to 71, 536 to 75, 396 to 77, 346 to 81, 313 to 84,
            279 to 82, 166 to 80, 93 to 83, 77 to 84)
        WandDesign.LOYAL -> listOf(73 to 69, 78 to 49, 90 to 42, 104 to 38, 119 to 42, 138 to 48,
            205 to 50, 312 to 50, 379 to 52, 439 to 53, 531 to 55, 620 to 57, 759 to 59, 875 to 58,
            884 to 62, 885 to 70, 878 to 75, 761 to 72, 619 to 72, 519 to 79, 431 to 78, 358 to 81,
            304 to 83, 215 to 83, 141 to 86, 118 to 95, 97 to 96, 82 to 88, 75 to 79)
    }
    return band.map { (x,y) -> (x+65) to (y+174) }
}

@Composable
internal fun FloatingCeremonyWand(art: ImageBitmap, design: WandDesign, description: String) {
    val contour = remember(design,art.width,art.height) {
        val points=ceremonyWandContour(design)
        Path().apply {
            points.forEachIndexed { index,(x,y) ->
                val px=x*art.width/1080f
                val py=y*art.height/720f
                if(index==0) moveTo(px,py) else lineTo(px,py)
            }
            close()
        }
    }
    val color=when(design){
        WandDesign.DEFIANT -> Color(0xFF8CE4DE)
        WandDesign.HEROIC -> Color(0xFF9DBFFF)
        WandDesign.HONOURABLE -> Color(0xFFFFA96B)
        WandDesign.LOYAL -> Color(0xFFFFDA87)
    }
    Canvas(Modifier.fillMaxSize().semantics {
        contentDescription=description
        role=Role.Image
    }) {
        val center=Offset(size.width*.5f,size.height*.5f)
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha=.20f),Color.Transparent),
            center=center,radius=size.height*.52f),radius=size.height*.52f,center=center)
        val factor=(size.height*.91f)/(art.width*(820f/1080f))
        withTransform({
            translate(center.x,center.y)
            rotate(-90f,pivot=Offset.Zero)
            scale(factor,factor,pivot=Offset.Zero)
            translate(-art.width*.5f,-art.height*(239f/720f))
        }) {
            clipPath(contour) { drawImage(art) }
        }
    }
}

/** Original licensed prop photo. The display mask excludes the photographed stairs,
 * retaining the weathered tip, entire brim, and both fabric ties. */
internal val sortingHatContour = listOf(
    349 to 5,338 to 18,320 to 35,299 to 58,288 to 72,283 to 95,294 to 107,299 to 135,
    302 to 171,309 to 179,322 to 183,328 to 193,325 to 204,350 to 203,345 to 222,
    337 to 236,329 to 247,318 to 256,318 to 268,327 to 275,330 to 296,312 to 322,
    300 to 342,306 to 366,315 to 383,336 to 399,343 to 406,318 to 410,300 to 420,
    287 to 424,263 to 424,251 to 415,254 to 399,255 to 374,261 to 343,275 to 320,
    278 to 295,289 to 270,281 to 261,267 to 271,243 to 280,209 to 289,191 to 292,
    166 to 286,153 to 272,147 to 263,140 to 267,129 to 281,119 to 309,113 to 319,
    103 to 331,77 to 344,58 to 351,43 to 341,37 to 337,56 to 328,71 to 314,85 to 294,
    94 to 278,109 to 263,127 to 255,133 to 244,123 to 226,128 to 211,145 to 211,154 to 197,
    173 to 188,192 to 184,194 to 175,190 to 165,189 to 152,196 to 140,202 to 138,
    203 to 117,207 to 97,215 to 78,222 to 63,232 to 51,244 to 40,261 to 29,275 to 21,
    295 to 14,321 to 9
)

@Composable
internal fun CompleteSortingHat(modifier:Modifier) {
    val art=ImageBitmap.imageResource(R.drawable.ceremony_sorting_hat_photo)
    val contour=remember(art.width,art.height) {
        Path().apply {
            sortingHatContour.forEachIndexed { index,(x,y) ->
                val px=x*art.width/403f
                val py=y*art.height/425f
                if(index==0) moveTo(px,py) else lineTo(px,py)
            }
            close()
        }
    }
    Canvas(modifier.semantics { contentDescription="The complete Sorting Hat"; role=Role.Image }) {
        val center=Offset(this.size.width*.5f,this.size.height*.5f)
        val radius=this.size.height*.74f
        drawCircle(Brush.radialGradient(listOf(Color(0x40F6A054),Color.Transparent),
            center=center,radius=radius),radius=radius,center=center)
        val factor=(this.size.height/art.height)*.965f
        withTransform({
            translate(center.x,center.y)
            scale(factor,factor,pivot=Offset.Zero)
            translate(-art.width*(193f/403f),-art.height*.5f)
        }) {
            clipPath(contour) { drawImage(art) }
        }
    }
}
