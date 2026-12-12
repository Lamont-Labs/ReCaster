package com.lamontlabs.recaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.*
import kotlinx.coroutines.launch

private val CeremonyGold=EmberGold
private val CeremonyBrass=ReCasterBrass
private val CeremonyOxblood=Color(0xFF512526)
private val CeremonyDark=Color(0xFF261719)
private val CeremonyIvory=Ivory
private val CeremonyButtonShape=RoundedCornerShape(14.dp)

internal data class SortingStageMetrics(val crestSize:Float,val stageHeight:Float)
internal fun sortingStageMetrics(widthDp:Int,heightDp:Int):SortingStageMetrics {
    val crest=(widthDp*.52f).coerceAtMost(228f)
    // Preserve the warmer aisle below the brim. Short displays can scroll the stage,
    // while the fixed footer remains available.
    val portraitHeight=maxOf(heightDp.toFloat(),widthDp*(1749f/899f))
    val scaledBrim=heightDp*.5f-portraitHeight*.04f
    // The heading and system bars already occupy the upper part of the
    // portrait. Reclaim that space on 16:9 phones so the selector clears the footer.
    val stage=maxOf(heightDp*.47f,scaledBrim+crest-167f)
    return SortingStageMetrics(crest,stage)
}

internal fun sortingStageHeightInAisle(width:Float,height:Float,top:Float,crest:Float):Float {
    val portraitHeight=maxOf(height,width*(1749f/899f))
    val brim=height*.5f-portraitHeight*.04f
    // A compact phone gets a narrow gap. A tall one leaves more of the
    // embedded stool visible while retaining plenty of room for selection.
    val gap=((height-650f)*.4f).coerceIn(8f,65f)
    return maxOf(crest+4f,brim+gap+crest-top)
}

internal data class CeremonyOption(val id:String,val label:String,val caption:String = "")
internal data class CeremonyStageMetrics(val wandHeight:Int,val crestHeight:Int,val spiritHeight:Int)
internal fun ceremonyStageMetrics(heightDp:Int):CeremonyStageMetrics =
    if(heightDp<650) CeremonyStageMetrics(306,156,204) else CeremonyStageMetrics(348,176,224)

@Composable
internal fun SortingHallBackdrop(modifier: Modifier) {
    CeremonyBackdrop(null, R.drawable.ceremony_sorting_great_hall, modifier,
        alignment = Alignment.CenterEnd, framing = SortingHallFraming,
        description = "Great Hall with the Sorting Hat on its stool")
}

@Composable
internal fun CeremonyBackdrop(art:ImageBitmap?, @DrawableRes fallback:Int, modifier:Modifier = Modifier, quiet:Boolean=false,
    alignment:Alignment=Alignment.Center, description:String?=null, framing:CeremonyFraming?=null) {
    Box(modifier.clipToBounds()) {
        val backdrop=Modifier.matchParentSize().then(if(quiet) Modifier.blur(5.dp,BlurredEdgeTreatment.Rectangle) else Modifier)
            .then(if(framing==null) Modifier else Modifier.graphicsLayer {
                scaleX=framing.zoom; scaleY=framing.zoom
                translationX=size.width*framing.shiftX; translationY=size.height*framing.shiftY
            })
        if(art==null) Image(painterResource(fallback),description,backdrop,alignment=alignment,contentScale=ContentScale.Crop)
        else Image(art,description,backdrop,alignment=alignment,contentScale=ContentScale.Crop)
        val wash=if(quiet) Brush.verticalGradient(
            0f to Color(0xC006101A), .28f to Color(0xA507111C), .57f to Color(0x90070F1A), .79f to Color(0xDF06101A), 1f to Color(0xF8061019))
        else Brush.verticalGradient(
            0f to Color(0x73050913), .24f to Color(0x33050913), .47f to Color(0x23050812), .68f to Color(0x9E060B15), 1f to Color(0xF2060B15))
        Box(Modifier.matchParentSize().background(wash))
    }
}

@Composable
internal fun CeremonyHeader(step:Int,title:String,subtitle:String?,compact:Boolean=false) {
    Column(Modifier.fillMaxWidth().padding(top=if(compact) 2.dp else 10.dp,bottom=2.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("THE WIZARD’S JOURNEY · $step OF 3",Modifier.fillMaxWidth(),
            style=MaterialTheme.typography.labelMedium,color=CeremonyGold,textAlign=TextAlign.Center)
        Text(title,Modifier.fillMaxWidth().semantics { heading() },style=if(compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
            fontFamily=ArcaneDisplay,color=Color(0xFFFFF3DE),textAlign=TextAlign.Center)
        if(subtitle!=null) Text(subtitle,Modifier.fillMaxWidth().padding(horizontal=8.dp),
            style=if(compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,fontFamily=ArcaneDisplay,color=CeremonyGold,textAlign=TextAlign.Center)
    }
}

@Composable
private fun EngravedControl(
    onClick:()->Unit, modifier:Modifier=Modifier, primary:Boolean=false,
    plate:SortingPlate?=null, isSelection:Boolean?=null,
    content:@Composable BoxScope.()->Unit
){
    val shape=RoundedCornerShape(topStart=13.dp,topEnd=13.dp,bottomStart=13.dp,bottomEnd=13.dp)
    val metal=plate?.let{Color(it.trim)}?:CeremonyGold
    val deepMetal=plate?.let{Color(it.shadow)}?:Color(0xFF9E6F3A)
    val fill=if(plate!=null) listOf(Color(plate.top),Color(plate.middle),Color(plate.depth))
        else if(primary) listOf(Color(0xFF763735),Color(0xFF4E2024),Color(0xFF281316))
        else listOf(Color(0xFF362625),Color(0xFF1D1519),Color(0xFF140E14))
    Box(modifier.clip(shape).background(Brush.verticalGradient(fill))
        .border(1.dp,Brush.verticalGradient(listOf(metal,deepMetal,metal.copy(alpha=.82f))),shape)
        .clickable(role=Role.Button,onClick=onClick)
        .then(if(isSelection==null) Modifier else Modifier.semantics { selected=isSelection }),
        contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize()){
            val d=4.dp.toPx()
            val cut=5.dp.toPx()
            val fine=metal.copy(alpha=if(primary) .73f else .42f)
            val inner=Path().apply {
                moveTo(d+cut,d);lineTo(size.width-d-cut,d);lineTo(size.width-d,d+cut)
                lineTo(size.width-d,size.height-d-cut);lineTo(size.width-d-cut,size.height-d)
                lineTo(d+cut,size.height-d);lineTo(d,size.height-d-cut);lineTo(d,d+cut);close()
            }
            drawPath(inner,fine,style=androidx.compose.ui.graphics.drawscope.Stroke(.65.dp.toPx()))
            if(primary) for(x in listOf(12.dp.toPx(),size.width-12.dp.toPx())){
                val r=2.6.dp.toPx()
                val lozenge=Path().apply{
                    moveTo(x,center.y-r);lineTo(x+r*.65f,center.y);lineTo(x,center.y+r)
                    lineTo(x-r*.65f,center.y);close()
                }
                drawPath(lozenge,metal)
            }
        }
        content()
    }
}

@Composable
internal fun CeremonyFooter(onBack:()->Unit,onContinue:()->Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,NightInk.copy(alpha=.70f))))
            .padding(horizontal=2.dp,vertical=2.dp)
    ){
        val rail=(maxWidth*.205f).coerceIn(61.dp,78.dp)
        TextButton(onClick=onBack,modifier=Modifier.align(Alignment.CenterStart).width(rail-4.dp).heightIn(min=48.dp),
            colors=ceremonyTextButtonColors(),contentPadding=PaddingValues(horizontal=4.dp,vertical=6.dp)){
            Text("Back",fontFamily=ArcaneDisplay,
                fontWeight=FontWeight.SemiBold,color=CeremonyIvory,textAlign=TextAlign.Center)
        }
        EngravedControl(onContinue,Modifier.align(Alignment.Center).padding(horizontal=rail).fillMaxWidth().heightIn(min=50.dp),primary=true){
            Text("Continue",Modifier.padding(horizontal=17.dp,vertical=8.dp),fontFamily=ArcaneDisplay,
                style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,
                letterSpacing=.45.sp,color=CeremonyIvory,textAlign=TextAlign.Center)
        }
    }
}

@Composable
internal fun CeremonyNameField(name:String,onName:(String)->Unit){
    val focus=LocalFocusManager.current
    OutlinedTextField(name,onName,singleLine=true,modifier=Modifier.fillMaxWidth(),
        shape=CeremonyButtonShape,colors=ceremonyFieldColors(),
        textStyle=MaterialTheme.typography.bodyLarge.copy(fontFamily=ArcaneDisplay,color=CeremonyIvory),
        label={ Text("Wizard name",fontFamily=ArcaneDisplay,fontWeight=FontWeight.SemiBold) },
        leadingIcon={
            Canvas(Modifier.size(23.dp)){
                val nib=Path().apply {
                    moveTo(size.width*.20f,size.height*.84f)
                    quadraticTo(size.width*.11f,size.height*.39f,size.width*.83f,size.height*.13f)
                    quadraticTo(size.width*.79f,size.height*.65f,size.width*.20f,size.height*.84f)
                }
                drawPath(nib,CeremonyBrass.copy(alpha=.88f))
                drawLine(CeremonyDark,Offset(size.width*.26f,size.height*.75f),
                    Offset(size.width*.66f,size.height*.30f),1.dp.toPx(),StrokeCap.Round)
                drawLine(CeremonyBrass,Offset(size.width*.14f,size.height*.91f),
                    Offset(size.width*.33f,size.height*.67f),1.2.dp.toPx(),StrokeCap.Round)
            }
        },
        keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Words,imeAction=ImeAction.Done),
        keyboardActions=KeyboardActions(onDone={focus.clearFocus()}))
}

@Composable
internal fun ceremonyTextButtonColors()=ButtonDefaults.textButtonColors(
    contentColor=CeremonyIvory,disabledContentColor=CeremonyBrass.copy(alpha=.40f))

@Composable
internal fun ceremonyFieldColors()=OutlinedTextFieldDefaults.colors(
    focusedBorderColor=CeremonyBrass,unfocusedBorderColor=CeremonyBrass.copy(alpha=.75f),
    focusedLabelColor=CeremonyIvory,unfocusedLabelColor=CeremonyIvory,cursorColor=CeremonyBrass,
    focusedTextColor=CeremonyIvory,unfocusedTextColor=CeremonyIvory,
    focusedContainerColor=CeremonyDark,unfocusedContainerColor=CeremonyDark.copy(alpha=.94f))

@Composable
internal fun CeremonyCarousel(
    options: List<CeremonyOption>,
    selected: String?,
    action: String,
    stageHeight: Dp?,
    onChoose: (String) -> Unit,
    compactNavigation: Boolean = false,
    paletteFor: (String)->SortingPlate? = { null },
    modifier: Modifier = Modifier,
    portrait: @Composable (CeremonyOption) -> Unit
) {
    if(options.isEmpty())return
    val start=options.indexOfFirst { it.id==selected }.coerceAtLeast(0)
    val pager=rememberPagerState(initialPage=start) { options.size }
    val scope=rememberCoroutineScope()
    val page=pager.settledPage.coerceIn(options.indices)
    val chosen=selected==options[page].id
    val plate=paletteFor(options[page].id)
    Column(modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(if(stageHeight==null) 3.dp else 7.dp)) {
        val stage=if(stageHeight==null) Modifier.weight(1f) else Modifier.height(stageHeight)
        HorizontalPager(state=pager,modifier=stage.fillMaxWidth()) { i ->
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                portrait(options[i])
            }
        }
        Row(Modifier.fillMaxWidth().semantics { liveRegion=LiveRegionMode.Polite },
            verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={scope.launch{pager.animateScrollToPage(page-1)}},enabled=page>0,
                modifier=Modifier.weight(1f).heightIn(min=48.dp),colors=ceremonyTextButtonColors(),
                contentPadding=PaddingValues(horizontal=0.dp,vertical=8.dp)) {
                if (compactNavigation) CeremonyArrow(previous=true, enabled=page>0)
                else Text("Previous",textAlign=TextAlign.Center)
            }
            if(compactNavigation) {
                EngravedControl(onClick={onChoose(options[page].id)},
                    modifier=Modifier.weight(4f).heightIn(min=57.dp),primary=chosen,plate=plate,isSelection=chosen) {
                    Column(Modifier.padding(horizontal=9.dp,vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Text(options[page].label,style=MaterialTheme.typography.titleMedium,fontFamily=ArcaneDisplay,
                            fontWeight=FontWeight.SemiBold,color=CeremonyIvory,textAlign=TextAlign.Center)
                        Text(if(chosen) "Selected" else action,style=MaterialTheme.typography.labelMedium,
                            color=CeremonyIvory,textAlign=TextAlign.Center)
                        Text("${page+1} of ${options.size}",color=plate?.let{Color(it.trim)}?:CeremonyGold,style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center)
                        if(options[page].caption.isNotBlank()) Text(options[page].caption,
                            color=CeremonyGold.copy(alpha=.92f),style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center)
                    }
                }
            } else Column(Modifier.weight(2f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(options[page].label,color=Color(0xFFF9EEE1),style=MaterialTheme.typography.titleLarge,
                    fontFamily=ArcaneDisplay,textAlign=TextAlign.Center)
                Text("${page+1} of ${options.size}",color=CeremonyGold,style=MaterialTheme.typography.labelMedium,textAlign=TextAlign.Center)
            }
            TextButton(onClick={scope.launch{pager.animateScrollToPage(page+1)}},enabled=page<options.lastIndex,
                modifier=Modifier.weight(1f).heightIn(min=48.dp),colors=ceremonyTextButtonColors(),
                contentPadding=PaddingValues(horizontal=0.dp,vertical=8.dp)) {
                if (compactNavigation) CeremonyArrow(previous=false, enabled=page<options.lastIndex)
                else Text("Next",textAlign=TextAlign.Center)
            }
        }
        if(!compactNavigation&&options[page].caption.isNotBlank()) Text(options[page].caption,Modifier.fillMaxWidth(),color=Color(0xFFE8DDEB),textAlign=TextAlign.Center)
        if(!compactNavigation) OutlinedButton(onClick={onChoose(options[page].id)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),
            shape=CeremonyButtonShape,border=BorderStroke(1.dp,CeremonyBrass),
            colors=ButtonDefaults.outlinedButtonColors(containerColor=if(chosen) CeremonyOxblood else CeremonyDark,
                contentColor=CeremonyIvory)) {
            Text(if(chosen) "Selected: ${options[page].label}" else action, textAlign=TextAlign.Center)
        }
    }
}

@Composable
private fun CeremonyArrow(previous: Boolean, enabled: Boolean) {
    Canvas(Modifier.size(22.dp).semantics { contentDescription=if(previous) "Previous" else "Next" }) {
        val direction=if(previous) -1f else 1f
        val tip=Offset(center.x+direction*size.width*.15f, center.y)
        val back=center.x-direction*size.width*.17f
        val color=CeremonyGold.copy(alpha=if(enabled) 1f else .35f)
        for (y in listOf(size.height*.22f,size.height*.78f))
            drawLine(color, Offset(back,y), tip, 2.dp.toPx(), StrokeCap.Round)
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
