package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val GiftLettering = FontFamily(Font(R.font.great_vibes_regular))
private val GiftTagLabels = FontFamily(Font(R.font.marcellus_regular))
private val SpruceInk = Color(0xFF203832)
private val ParchmentShape = RoundedCornerShape(topStart=11.dp,topEnd=31.dp,bottomStart=11.dp,bottomEnd=12.dp)

internal data class GiftWrapLayout(
    val tagLeft:Float,val tagTop:Float,val tagWidth:Float,val ribbonX:Float,val ribbonY:Float,
    val controlY:Float,val scissorTarget:Float
)

internal fun giftWrapLayout(width:Float,height:Float):GiftWrapLayout {
    val w=width.coerceAtLeast(100f)
    val h=height.coerceAtLeast(100f)
    return GiftWrapLayout((w*.064f).coerceIn(14f,28f),(h*.089f).coerceIn(16f,66f),
        (w*.56f).coerceAtMost(225f),w*.5f,h*.5f,h*.5f,minOf(w*.68f,h*.55f,270f))
}

@Composable
internal fun GiftWrappingScreen(tag:GiftWrapTag,onUnwrap:()->Unit) {
    val scope=rememberCoroutineScope()
    val currentUnwrap=rememberUpdatedState(onUnwrap)
    val reveal=remember{Animatable(0f)}
    var opening by remember{mutableStateOf(false)}
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF112E2D))) {
        val layout=giftWrapLayout(maxWidth.value,maxHeight.value)
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha=1f-reveal.value
            scaleX=1f+.045f*reveal.value
            scaleY=scaleX
        }) {
            Image(painterResource(R.drawable.gift_woodland_paper), null,Modifier.matchParentSize(),
                contentScale=ContentScale.Crop)
            WovenRibbon()
            Canvas(Modifier.matchParentSize()) {
                val tagAnchor=Offset(layout.tagLeft.dp.toPx()+layout.tagWidth.dp.toPx()-23.dp.toPx(),
                    layout.tagTop.dp.toPx()+15.dp.toPx())
                val loop=Path().apply {
                    moveTo(tagAnchor.x+9.dp.toPx(),0f)
                    cubicTo(tagAnchor.x+12.dp.toPx(),tagAnchor.y*.45f,tagAnchor.x-12.dp.toPx(),
                        tagAnchor.y*.74f,tagAnchor.x,tagAnchor.y)
                }
                drawPath(loop,Color(0x99401918),style=Stroke(3.0.dp.toPx(),cap=StrokeCap.Round))
                drawPath(loop,Color(0xFFDCB977),style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
            }
            GiftTag(tag,Modifier.align(Alignment.TopStart)
                .padding(start=layout.tagLeft.dp,top=layout.tagTop.dp).width(layout.tagWidth.dp))
            val controlShape=RoundedCornerShape(24.dp)
            Box(Modifier.align(Alignment.Center).width(layout.scissorTarget.dp).aspectRatio(600f/398f)
                .drawBehind {
                    val focus=size.width*.52f
                    drawOval(Brush.radialGradient(
                        0f to Color(0xA5391425),.66f to Color(0x54391425),1f to Color.Transparent,
                        center=center,radius=focus),
                        topLeft=Offset(0f,size.height*.14f),size=Size(size.width,size.height*.72f))
                }
                .clickable(enabled=!opening,role=Role.Button,onClickLabel="Cut ribbon") {
                    if(!opening) {
                        opening=true
                        if(!ValueAnimator.areAnimatorsEnabled()) currentUnwrap.value() else scope.launch {
                            reveal.animateTo(1f,tween(350,easing=FastOutSlowInEasing))
                            currentUnwrap.value()
                        }
                    }
                }.semantics { contentDescription="Cut ribbon to open gift" }) {
                RibbonScissors(Modifier.fillMaxSize().padding(bottom=12.dp),reveal.value)
                Text("Cut ribbon",Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp)
                    .shadow(4.dp,controlShape)
                    .background(Color(0xFF3A2024),controlShape)
                    .border(.8.dp,Color(0xFFD8AD72),controlShape)
                    .padding(horizontal=17.dp,vertical=3.dp),
                    color=Color(0xFFFFE7BB),fontFamily=GiftTagLabels,fontSize=12.sp,
                    letterSpacing=1.15.sp,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center)
            }
        }
    }
}

@Composable
private fun GiftTag(tag:GiftWrapTag,modifier:Modifier=Modifier) {
    Box(modifier.rotate(-5f).shadow(12.dp,ParchmentShape).background(
        Brush.linearGradient(listOf(Color(0xFFFFF4D8),Color(0xFFF6E7C5),Color(0xFFE3CA9B))),ParchmentShape
    )) {
        Canvas(Modifier.matchParentSize()) {
            val w=size.width; val h=size.height
            val trim=Path().apply {
                moveTo(8.dp.toPx(),11.dp.toPx());lineTo(w-33.dp.toPx(),11.dp.toPx())
                quadraticTo(w-13.dp.toPx(),11.dp.toPx(),w-9.dp.toPx(),31.dp.toPx())
                lineTo(w-9.dp.toPx(),h-9.dp.toPx());lineTo(8.dp.toPx(),h-9.dp.toPx());close()
            }
            drawPath(trim,Color(0xAAAB8550),style=Stroke(.85.dp.toPx()))
            val eye=Offset(w-22.dp.toPx(),17.dp.toPx())
            drawCircle(Color(0xFF85613A),4.dp.toPx(),eye)
            drawCircle(Color(0xFFE7C58A),2.35.dp.toPx(),eye)
            drawCircle(Color(0xFFC9A16A),6.dp.toPx(),eye,style=Stroke(.68.dp.toPx()))
            val x=w-18.dp.toPx();val y=h-18.dp.toPx()
            drawLine(Color(0xFF987747),Offset(x-14.dp.toPx(),y+4.dp.toPx()),Offset(x,y-5.dp.toPx()),1.dp.toPx())
            drawOval(Color(0xFF7D8760),Offset(x-12.dp.toPx(),y-5.dp.toPx()),Size(5.dp.toPx(),8.dp.toPx()))
            drawOval(Color(0xFF7D8760),Offset(x-7.dp.toPx(),y-7.dp.toPx()),Size(4.dp.toPx(),7.dp.toPx()))
        }
        Column(Modifier.padding(start=17.dp,top=10.dp,end=25.dp,bottom=10.dp),
            verticalArrangement=Arrangement.spacedBy(1.dp)) {
            TagLine("To",tag.recipient,29)
            TagLine("From",tag.sender,27)
        }
    }
}

@Composable
private fun TagLine(label:String,value:String,nameSize:Int) {
    val heart=value.endsWith("❤️")||value.endsWith("♥")||value.endsWith("❤")
    val name=if(heart) value.trimEnd('♥','❤','\uFE0F').trimEnd() else value
    val address=buildAnnotatedString {
        withStyle(SpanStyle(fontFamily=GiftTagLabels,fontSize=11.sp,letterSpacing=.55.sp,color=SpruceInk)){
            append(label)
        }
        append("\u00A0\u00A0")
        withStyle(SpanStyle(fontFamily=GiftLettering,fontSize=nameSize.sp,color=SpruceInk)) { append(name) }
        if(heart) {
            append("\u00A0")
            withStyle(SpanStyle(fontFamily=FontFamily.SansSerif,fontSize=14.sp,color=Color(0xFFA83044))) { append("♥") }
        }
    }
    Text(address,fontSize=nameSize.sp,lineHeight=(nameSize+3).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable
private fun WovenRibbon(){
    Canvas(Modifier.fillMaxSize()) {
        val cx=size.width*.5f
        val cy=size.height*.5f
        val across=minOf(82.dp.toPx(),size.height*.21f)
        val down=minOf(47.dp.toPx(),size.width*.14f)
        val gold=Color(0xFFD9A263)
        val goldLow=Color(0xFF744333)
        val linen=Color(0xFFDBA28C)
        val burgundy=listOf(
            0f to Color(0xFF310F1E),.08f to Color(0xFF6E283B),.23f to Color(0xFF9B4A5C),
            .40f to Color(0xFF813548),.58f to Color(0xFF602134),.82f to Color(0xFF6A2939),
            .92f to Color(0xFF421523),1f to Color(0xFF250D18))
        fun warpedBand(x:Float,y:Float,w:Float,h:Float,horizontal:Boolean) {
            for(i in 9 downTo 1) {
                val drop=i*.95.dp.toPx()
                drawRect(Color(0xFF110B0D).copy(alpha=.045f+(.012f*(10-i))),
                    Offset(x+drop*.28f,y+drop*.70f),Size(w+drop*.38f,h+drop*.51f))
            }
            val volume=if(horizontal) Brush.verticalGradient(*burgundy.toTypedArray(),startY=y,endY=y+h)
                else Brush.horizontalGradient(*burgundy.toTypedArray(),startX=x,endX=x+w)
            drawRect(volume,Offset(x,y),Size(w,h))
            clipRect(left=x,top=y,right=x+w,bottom=y+h) {
                val knit=1.35.dp.toPx()
                val run=if(horizontal) w else h
                val depth=if(horizontal) h else w
                val steps=(depth/knit).toInt()
                // Fine warped and weft threads, broken at deterministic positions
                // so the ribbon reads as material rather than a flat gradient.
                for(i in 0..steps) {
                    val a=i*knit
                    val fray=((i*17)%13)/13f
                    val threadAlpha=.024f+fray*.044f
                    val start=if(horizontal) Offset(x,y+a) else Offset(x+a,y)
                    val end=if(horizontal) Offset(x+w,y+a) else Offset(x+a,y+h)
                    drawLine(linen.copy(alpha=threadAlpha),start,end,.34.dp.toPx())
                    drawLine(Color(0xFF371022).copy(alpha=.12f),start+Offset(.46f,.49f),end+Offset(.46f,.49f),.23.dp.toPx())
                }
                val bar=5.1.dp.toPx()
                for(i in 0..(run/bar).toInt()) {
                    val f=i*bar
                    val from=if(horizontal) Offset(x+f,y) else Offset(x,y+f)
                    val to=if(horizontal) Offset(x+f+depth*.16f,y+h) else Offset(x+w,y+f+depth*.16f)
                    drawLine(linen.copy(alpha=if(i%4==0).056f else .036f),from,to,.40.dp.toPx())
                }
                val glint=if(horizontal) Brush.horizontalGradient(
                    0f to Color.Transparent,.23f to Color(0x27FFE0AF),.52f to Color(0x0EFFD8AC),
                    .79f to Color(0x20E1A49E),1f to Color.Transparent,startX=x,endX=x+w)
                    else Brush.verticalGradient(
                    0f to Color.Transparent,.20f to Color(0x11FAC195),.48f to Color.Transparent,
                    .72f to Color(0x30E5AC94),1f to Color.Transparent,startY=y,endY=y+h)
                drawRect(glint,Offset(x,y),Size(w,h))
                for(edge in listOf(2.3.dp.toPx(),depth-2.7.dp.toPx())) {
                    fun p(d:Float,t:Float)=if(horizontal) Offset(x+t,y+d) else Offset(x+d,y+t)
                    drawLine(goldLow,p(edge,0f),p(edge,run),2.15.dp.toPx())
                    drawLine(gold,p(edge-.43.dp.toPx(),0f),p(edge-.43.dp.toPx(),run),.90.dp.toPx())
                    drawLine(Color(0x64996039),p(edge+1.9.dp.toPx(),0f),p(edge+1.9.dp.toPx(),run),.62.dp.toPx())
                    val stitch=3.5.dp.toPx()
                    for(j in 0..(run/stitch).toInt()){
                        val t=j*stitch
                        drawLine(if(j%5==0) Color(0xFFFFD8A1) else Color(0x8CFAC48B),
                            p(edge-1.dp.toPx(),t),p(edge+.5.dp.toPx(),t+1.2.dp.toPx()),.51.dp.toPx(),StrokeCap.Round)
                    }
                }
            }
        }
        warpedBand(cx-down*.5f,0f,down,size.height,false)
        warpedBand(0f,cy-across*.5f,size.width,across,true)
        val tie=Path().apply {
            val l=cx-down*.43f; val r=cx+down*.46f; val t=cy-across*.47f; val b=cy+across*.49f
            moveTo(l,t+3.dp.toPx()); cubicTo(cx-down*.16f,t-4.dp.toPx(),r,t,r,t+6.dp.toPx())
            cubicTo(r-3.dp.toPx(),cy,r+1.dp.toPx(),b-2.dp.toPx(),r-4.dp.toPx(),b)
            cubicTo(cx,b+4.dp.toPx(),l,b,l,b-6.dp.toPx())
            cubicTo(l+4.dp.toPx(),cy,l-4.dp.toPx(),t+4.dp.toPx(),l,t+3.dp.toPx());close()
        }
        drawPath(tie,Brush.horizontalGradient(
            .0f to Color(0xFF471D2C),.30f to Color(0xFFAE5965),.51f to Color(0xFF8A3D51),
            .78f to Color(0xFF672135),1f to Color(0xFF3B1424),startX=cx-down*.45f,endX=cx+down*.46f))
        drawPath(tie,Color(0xB3472030),style=Stroke(1.55.dp.toPx()))
    }
}

@Composable
private fun RibbonScissors(modifier:Modifier,opening:Float){
    Image(painterResource(R.drawable.gift_brass_scissors),null,modifier.graphicsLayer {
        rotationZ=-6f*opening
        translationY=-6.dp.toPx()*opening
    },contentScale=ContentScale.Fit)
}
