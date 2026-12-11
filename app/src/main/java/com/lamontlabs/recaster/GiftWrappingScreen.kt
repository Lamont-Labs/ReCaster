package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.sin

private val PaperNavy = Color(0xFF132D52)
private val GiftInk = Color(0xFF102640)
private val GiftSilk = Color(0xFFDDF0FF)
private val GiftLettering = FontFamily(Font(R.font.playfair_display_regular))

@Composable
internal fun GiftWrappingScreen(tag:GiftWrapTag,onUnwrap:()->Unit) {
    val scope=rememberCoroutineScope()
    val learn=rememberUpdatedState(onUnwrap)
    val unfold=remember{Animatable(0f)}
    var opening by remember{mutableStateOf(false)}
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF091426))) {
        val topSpace=minOf(maxHeight*.40f,350.dp)
        Box(Modifier.fillMaxSize().graphicsLayer{
            alpha=1f-unfold.value
            scaleX=1f+(.095f*unfold.value);scaleY=scaleX
        }.clickable(enabled=!opening,role=Role.Button,onClickLabel="Unwrap gift") {
            if(!opening){
                opening=true
                if(!ValueAnimator.areAnimatorsEnabled()) learn.value() else scope.launch {
                    unfold.animateTo(1f,tween(310,easing=FastOutSlowInEasing))
                    learn.value()
                }
            }
        }) {
            WrappingPaper()
            Column(Modifier.align(Alignment.TopCenter).widthIn(max=410.dp).fillMaxWidth().safeDrawingPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal=30.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Spacer(Modifier.height(topSpace))
                Box(Modifier.rotate(-5f).widthIn(max=279.dp).fillMaxWidth().shadow(15.dp,RoundedCornerShape(topStart=7.dp,topEnd=23.dp,bottomEnd=11.dp,bottomStart=9.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF4FAFF),Color(0xFFDDEDFB),Color(0xFFBDD5ED))),
                        RoundedCornerShape(topStart=7.dp,topEnd=23.dp,bottomEnd=11.dp,bottomStart=9.dp)),
                    contentAlignment=Alignment.Center) {
                    Canvas(Modifier.matchParentSize()) {
                        val inset=9.dp.toPx()
                        val border=Path().apply{
                            moveTo(inset,inset);lineTo(size.width-inset*2.6f,inset)
                            lineTo(size.width-inset,size.height*.26f);lineTo(size.width-inset,size.height-inset)
                            lineTo(inset,size.height-inset);close()
                        }
                        drawPath(border,Color(0xFF7B99B8),style=Stroke(1.dp.toPx()))
                        drawCircle(Color(0xFF6B8BAE),radius=3.dp.toPx(),center=Offset(size.width*.89f,size.height*.24f))
                    }
                    Column(Modifier.padding(horizontal=23.dp,vertical=25.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Text("To ${tag.recipient}",fontFamily=GiftLettering,color=GiftInk,fontSize=31.sp,
                            lineHeight=37.sp,textAlign=TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text("From ${tag.sender}",fontFamily=GiftLettering,fontStyle=FontStyle.Italic,
                            color=GiftInk,fontSize=20.sp,lineHeight=26.sp,textAlign=TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(49.dp))
                Box(Modifier.background(Color(0xC0091730),RoundedCornerShape(50)).padding(horizontal=20.dp,vertical=12.dp)){
                    Text("Tap to unwrap",color=GiftSilk,fontSize=16.sp,textAlign=TextAlign.Center)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun WrappingPaper(){
    Canvas(Modifier.fillMaxSize()){
        val w=size.width;val h=size.height;val pivot=Offset(w*.50f,h*.385f)
        val u=w.coerceIn(1f,h)*.13f
        drawRect(Brush.radialGradient(listOf(Color(0xFF395F90),PaperNavy,Color(0xFF07152D)),
            center=Offset(w*.20f,h*.10f),radius=h*.95f))
        val grid=51.dp.toPx()
        val line=.66.dp.toPx()
        fun star(c:Offset,s:Float){
            val path=Path().apply{
                moveTo(c.x,c.y-s);lineTo(c.x+s*.18f,c.y-s*.18f);lineTo(c.x+s,c.y)
                lineTo(c.x+s*.18f,c.y+s*.18f);lineTo(c.x,c.y+s);lineTo(c.x-s*.18f,c.y+s*.18f)
                lineTo(c.x-s,c.y);lineTo(c.x-s*.18f,c.y-s*.18f);close()
            }
            drawPath(path,Color(0x80B6D5F5))
        }
        rotate(-22f,pivot){
            val far=1+ceil(h/grid).toInt()
            for(i in -far..far)for(j in -far..far){
                val x=pivot.x+i*grid
                val y=pivot.y+j*grid
                if(x !in -w..2*w||y !in -h..2*h) continue
                val c=Offset(x,y)
                if((i+j)%2==0){
                    for(a in 0 until 6)rotate(a*60f,c){
                        val q=grid*.16f
                        drawLine(Color(0x668EB8E5),c,Offset(x,y-q),line,StrokeCap.Round)
                        drawLine(Color(0x668EB8E5),Offset(x,y-q*.62f),Offset(x-q*.27f,y-q*.84f),line)
                        drawLine(Color(0x668EB8E5),Offset(x,y-q*.62f),Offset(x+q*.27f,y-q*.84f),line)
                    }
                } else star(c,grid*.106f)
                drawCircle(Color(0x5EAACFED),line*1.3f,c+Offset(grid*.48f,grid*.49f))
            }
        }
        val satin=listOf(Color(0xFF6085AD),Color(0xFFADCBE6),Color(0xFFF0F7FF),
            Color(0xFF8CACCF),Color(0xFFC1D8F1),Color(0xFF658DB9))
        drawRect(Color(0x4A071120),Offset(pivot.x-u*.57f,0f),Size(u*1.18f,h))
        drawRect(Brush.horizontalGradient(satin,startX=pivot.x-u*.5f,endX=pivot.x+u*.5f),
            Offset(pivot.x-u*.5f,0f),Size(u,h))
        drawRect(Color(0x66050F22),Offset(0f,pivot.y-u*.52f),Size(w,u*1.16f))
        drawRect(Brush.verticalGradient(satin,startY=pivot.y-u*.5f,endY=pivot.y+u*.5f),
            Offset(0f,pivot.y-u*.5f),Size(w,u))
        val bow=Path().apply{
            moveTo(pivot.x,pivot.y)
            cubicTo(pivot.x-u*1.05f,pivot.y-u*1.13f,pivot.x-u*2.34f,pivot.y-u*1.0f,pivot.x-u*1.65f,pivot.y-u*.12f)
            cubicTo(pivot.x-u*1.30f,pivot.y+u*.30f,pivot.x-u*.36f,pivot.y+u*.25f,pivot.x,pivot.y)
            cubicTo(pivot.x+u*1.1f,pivot.y-u*1.19f,pivot.x+u*2.32f,pivot.y-u*.99f,pivot.x+u*1.72f,pivot.y-u*.12f)
            cubicTo(pivot.x+u*1.32f,pivot.y+u*.31f,pivot.x+u*.37f,pivot.y+u*.24f,pivot.x,pivot.y)
            close()
        }
        drawPath(bow,Brush.radialGradient(listOf(Color(0xFFF3FAFF),Color(0xFF92B5D8),Color(0xFF466F9A)),
            pivot-Offset(0f,u*.40f),u*2f))
        drawPath(bow,Color(0xB5E4F1FF),style=Stroke(1.dp.toPx()))
        drawCircle(Color(0xFFDAE9F8),radius=u*.21f,center=pivot)
        for(i in 0..3) drawLine(Color(0x78EBF7FF),pivot+Offset(u*.03f*i,0f),
            pivot+Offset(u*(1.24f+i*.04f),sin(i*.7f)*u*.14f-u*.24f),line)
    }
}
