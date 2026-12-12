package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val GiftLettering = FontFamily(Font(R.font.great_vibes_regular))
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
        (w*.60f).coerceAtMost(226f),w*.5f,h*.5f,h*.5f,(w*.48f).coerceAtMost(200f))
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
            VelvetRibbon()
            Canvas(Modifier.matchParentSize()) {
                val tagAnchor=Offset(layout.tagLeft.dp.toPx()+layout.tagWidth.dp.toPx()*.80f,
                    layout.tagTop.dp.toPx()+34.dp.toPx())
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
            Column(Modifier.align(Alignment.Center).width(layout.scissorTarget.dp).heightIn(min=92.dp)
                .clickable(enabled=!opening,role=Role.Button,onClickLabel="Unwrap gift") {
                    if(!opening) {
                        opening=true
                        if(!ValueAnimator.areAnimatorsEnabled()) currentUnwrap.value() else scope.launch {
                            reveal.animateTo(1f,tween(350,easing=FastOutSlowInEasing))
                            currentUnwrap.value()
                        }
                    }
                }.semantics { contentDescription="Tap to unwrap" },
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                RibbonScissors(Modifier.fillMaxWidth().aspectRatio(600f/398f),reveal.value)
                Text("Tap",color=Color(0xFFFFF4D7),fontSize=16.sp,fontWeight=FontWeight.SemiBold,
                    style=androidx.compose.ui.text.TextStyle(shadow=androidx.compose.ui.graphics.Shadow(Color(0xDD290D1B),Offset(0f,1f),4f)),
                    lineHeight=20.sp,textAlign=TextAlign.Center)
            }
        }
    }
}

@Composable
private fun GiftTag(tag:GiftWrapTag,modifier:Modifier=Modifier) {
    Box(modifier.rotate(-7f).shadow(12.dp,ParchmentShape).background(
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
            val eye=Offset(w-22.dp.toPx(),23.dp.toPx())
            drawCircle(Color(0xFF85613A),4.dp.toPx(),eye)
            drawCircle(Color(0xFFE7C58A),2.35.dp.toPx(),eye)
            drawCircle(Color(0xFFC9A16A),6.dp.toPx(),eye,style=Stroke(.68.dp.toPx()))
            val x=w-21.dp.toPx();val y=h-20.dp.toPx()
            drawLine(Color(0xFF987747),Offset(x-14.dp.toPx(),y+4.dp.toPx()),Offset(x,y-5.dp.toPx()),1.dp.toPx())
            drawOval(Color(0xFF7D8760),Offset(x-12.dp.toPx(),y-5.dp.toPx()),Size(5.dp.toPx(),8.dp.toPx()))
            drawOval(Color(0xFF7D8760),Offset(x-7.dp.toPx(),y-7.dp.toPx()),Size(4.dp.toPx(),7.dp.toPx()))
        }
        Column(Modifier.padding(start=21.dp,top=15.dp,end=30.dp,bottom=16.dp)) {
            Text("To ${tag.recipient}",fontFamily=GiftLettering,fontSize=35.sp,lineHeight=39.sp,color=SpruceInk)
            Spacer(Modifier.height(1.dp))
            Text("From ${tag.sender}",fontFamily=GiftLettering,fontSize=26.sp,lineHeight=31.sp,color=SpruceInk)
        }
    }
}

@Composable
private fun VelvetRibbon(){
    Canvas(Modifier.fillMaxSize()) {
        val cx=size.width*.5f;val cy=size.height*.5f
        val across=92.dp.toPx().coerceAtMost(size.height*.22f)
        val down=44.dp.toPx().coerceAtMost(size.width*.13f)
        val velvet=listOf(Color(0xFF652839),Color(0xFFA54A51),Color(0xFF89353E),Color(0xFF6C2234),Color(0xFF441B28))
        fun edge(a:Offset,b:Offset) {
            drawLine(Color(0xFFDBA66F),a,b,.8.dp.toPx())
            drawLine(Color(0x50F2CA96),a,b,2.2.dp.toPx())
        }
        drawRect(Color(0x4C051312),Offset(cx-down*.5f+2.dp.toPx(),0f),Size(down+4.dp.toPx(),size.height))
        drawRect(Brush.horizontalGradient(velvet,cx-down*.5f,cx+down*.5f),Offset(cx-down*.5f,0f),Size(down,size.height))
        for (x in listOf(cx-down*.5f+2.dp.toPx(),cx+down*.5f-2.dp.toPx())) edge(Offset(x,0f),Offset(x,size.height))
        drawRect(Color(0x7207110D),Offset(0f,cy-across*.5f+5.dp.toPx()),Size(size.width,across+4.dp.toPx()))
        drawRect(Brush.verticalGradient(velvet,cy-across*.5f,cy+across*.5f),Offset(0f,cy-across*.5f),Size(size.width,across))
        for (y in listOf(cy-across*.5f+2.5.dp.toPx(),cy+across*.5f-2.5.dp.toPx())) edge(Offset(0f,y),Offset(size.width,y))
        val thread=Color(0x28E2AE92)
        for(i in 1..20) {
            val y=cy-across*.5f+i*across/21f
            drawLine(thread,Offset(0f,y),Offset(size.width,y),.24.dp.toPx())
        }
    }
}

@Composable
private fun RibbonScissors(modifier:Modifier,opening:Float){
    Image(painterResource(R.drawable.gift_brass_scissors),null,modifier.graphicsLayer {
        rotationZ=-6f*opening
        translationY=-6.dp.toPx()*opening
    },contentScale=ContentScale.Fit)
}
