package com.lamontlabs.recaster

import android.os.Bundle
import android.media.AudioTrack
import android.media.AudioAttributes
import android.media.AudioFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.ble.*
import com.lamontlabs.recaster.spell.*

private val ArcaneGold=Color(0xFFE9C77B)
private val ArcaneInk=Color(0xFF100D19)

@Composable
private fun ArcaneSigil(modifier:Modifier=Modifier){
 Canvas(modifier){
  val r=size.minDimension*0.43f
  val c=center
  drawCircle(Brush.radialGradient(listOf(Color(0x665D3899),Color.Transparent),center=c,radius=r*1.2f),radius=r*1.2f)
  for(f in listOf(1f,0.86f,0.61f))drawCircle(ArcaneGold.copy(alpha=if(f==1f)0.65f else 0.25f),radius=r*f,style=Stroke(width=1.dp.toPx()))
  for(i in 0 until 48){
   val a=i*Math.PI/24
   fun point(scale:Float)=Offset(c.x+(kotlin.math.cos(a)*r*scale).toFloat(),c.y+(kotlin.math.sin(a)*r*scale).toFloat())
   drawLine(ArcaneGold.copy(alpha=if(i%4==0)0.8f else 0.25f),point(if(i%4==0)0.89f else 0.95f),point(1f),strokeWidth=1.dp.toPx())
  }
  val vertices=(0 until 8).map{i->val a=i*Math.PI/4-Math.PI/2;Offset(c.x+(kotlin.math.cos(a)*r*0.61).toFloat(),c.y+(kotlin.math.sin(a)*r*0.61).toFloat())}
  for(i in vertices.indices)drawLine(ArcaneGold.copy(alpha=0.55f),vertices[i],vertices[(i+3)%8],strokeWidth=1.dp.toPx())
  drawCircle(ArcaneGold,radius=3.dp.toPx())
 }
}

@Composable
private fun ArcaneBackdrop(){
 Canvas(Modifier.fillMaxSize()){
  drawRect(Brush.verticalGradient(listOf(Color(0xFF241831),ArcaneInk,Color(0xFF08070D))))
  drawCircle(Brush.radialGradient(listOf(Color(0x443F286F),Color.Transparent),center=Offset(size.width*0.5f,size.height*0.24f),radius=size.width),radius=size.width,center=Offset(size.width*0.5f,size.height*0.24f))
  for(i in 0 until 90){
   val x=((i*137+19)%997)/997f*size.width
   val y=((i*263+71)%991)/991f*size.height
   drawCircle(ArcaneGold.copy(alpha=0.10f+(i%5)*0.035f),radius=(0.5f+i%3*0.35f).dp.toPx(),center=Offset(x,y))
  }
 }
}


// Original ReCaster vector emblems: illustrative artwork, not casting gestures.
private val SpellArtwork=mapOf(
 "Aberto" to "M30 80 V20 H70 V80 M30 20 L58 30 V70 L30 80 M49 49 H53",
 "Accio" to "M15 25 L45 50 L15 75 M35 25 L65 50 L35 75 M76 40 L86 50 L76 60",
 "Aguamenti" to "M50 12 Q18 53 28 70 Q50 94 72 70 Q82 53 50 12 M36 62 Q40 74 50 75",
 "Alohomora" to "M28 48 V32 Q28 12 50 12 Q72 12 72 32 M22 48 H78 V83 H22 Z M50 59 V72",
 "Appare Vestigium" to "M20 70 Q10 54 28 44 Q46 48 39 65 Z M55 39 Q45 23 63 13 Q81 17 74 34 Z M22 80 H36 M57 49 H71",
 "Arania Exumai" to "M50 30 Q30 30 30 52 Q30 75 50 75 Q70 75 70 52 Q70 30 50 30 M35 38 L15 20 M30 48 L10 43 M30 58 L10 65 M35 68 L15 85 M65 38 L85 20 M70 48 L90 43 M70 58 L90 65 M65 68 L85 85 M15 90 L85 10",
 "Ascendio" to "M25 55 L50 20 L75 55 M35 72 L50 50 L65 72 M50 50 V90",
 "Bombarda" to "M50 12 L58 37 L84 20 L69 45 L92 50 L69 59 L84 82 L58 68 L50 92 L42 68 L16 82 L31 59 L8 50 L31 45 L16 20 L42 37 Z",
 "Brachiabindo" to "M20 20 L36 42 L64 58 L80 80 M80 20 L64 42 L36 58 L20 80 M28 35 L72 65 M28 65 L72 35",
 "Cantis" to "M30 72 V25 L75 15 V62 M30 72 Q10 60 18 80 Q30 90 30 72 M75 62 Q55 50 63 70 Q75 80 75 62",
 "Colloportus" to "M20 15 H80 V85 H20 Z M35 25 V75 M65 25 V75 M28 50 H72 M45 43 L55 57 M55 43 L45 57",
 "Colloshoo" to "M20 22 V55 L40 67 V80 H10 V65 L20 55 M65 22 V55 L85 67 V80 H55 V65 L65 55 M8 90 H92",
 "Colovaria" to "M50 12 L82 38 L70 80 H30 L18 38 Z M50 12 V50 L18 38 M50 50 L82 38 M50 50 L70 80 M50 50 L30 80",
 "Confringo" to "M15 75 L42 48 L32 35 L60 12 L52 40 L78 35 L58 57 L85 80 M40 65 L30 88",
 "Confundo" to "M50 50 Q20 15 15 50 Q15 85 50 75 Q85 65 75 35 Q65 10 40 25 Q20 40 50 60 Q65 65 65 45",
 "Depulso" to "M20 50 H80 M58 28 L80 50 L58 72 M18 25 L35 50 L18 75",
 "Descendo" to "M25 45 L50 80 L75 45 M35 28 L50 50 L65 28 M50 10 V50",
 "Evanesco" to "M20 25 H65 V70 H20 Z M72 25 H80 M85 40 H92 M72 55 H80 M82 72 H90 M50 15 V8",
 "Everte Statum" to "M25 20 L50 35 L40 55 L70 75 M40 55 L15 65 M50 35 L75 25 M70 75 L90 70 M70 75 L65 90",
 "Expecto Patronum" to "M25 82 Q20 55 45 42 L40 25 L25 10 M40 25 L55 10 M45 42 L60 35 L75 45 L65 55 L50 55 Q70 70 75 85 M25 82 H75",
 "Expelliarmus" to "M15 80 L72 23 M65 15 L80 30 M20 72 L30 82 M45 20 L35 10 M82 50 L94 55 M50 85 L55 95",
 "Expulso" to "M50 50 L15 15 M50 50 L85 15 M50 50 L15 85 M50 50 L85 85 M15 35 V15 H35 M65 15 H85 V35 M15 65 V85 H35 M65 85 H85 V65",
 "Finestra" to "M15 15 H85 V85 H15 Z M50 15 V85 M15 50 H85 M50 50 L70 25 M50 50 L30 75",
 "Finite" to "M20 20 L80 80 M80 20 L20 80 M50 12 V20 M50 80 V88 M12 50 H20 M80 50 H88",
 "Flagrate" to "M15 80 Q35 10 50 40 Q65 65 85 15 M30 70 L65 70 M40 82 H75",
 "Flipendo" to "M20 65 Q10 20 50 20 Q90 20 80 65 M65 50 L80 65 L95 50 M20 80 H60",
 "Fulgari" to "M50 10 L28 52 H48 L40 90 L78 42 H55 Z",
 "Glacius" to "M50 10 V90 M15 30 L85 70 M15 70 L85 30 M38 18 L50 30 L62 18 M38 82 L50 70 L62 82 M15 45 L32 40 L28 23 M72 77 L68 60 L85 55",
 "Herbivicus" to "M50 88 V35 M50 55 Q12 55 15 20 Q50 20 50 55 M50 70 Q88 70 85 35 Q50 35 50 70",
 "Immobulus" to "M25 20 H40 V80 H25 Z M60 20 H75 V80 H60 Z",
 "Impedimenta" to "M15 20 H85 M15 40 H85 M15 60 H85 M15 80 H85 M30 20 V80 M70 20 V80",
 "Incarcerous" to "M20 20 H80 V80 H20 Z M35 20 V80 M50 20 V80 M65 20 V80 M20 35 H80 M20 65 H80",
 "Incendio" to "M50 10 Q85 45 75 72 Q50 98 25 72 Q12 50 42 25 Q38 55 55 50 Q65 35 50 10 Z M50 60 Q30 80 50 85 Q70 80 50 60",
 "Langlock" to "M15 45 Q50 15 85 45 Q50 85 15 45 M25 45 H75 M40 35 V60 M60 35 V60",
 "Locomotor" to "M20 45 H70 V75 H20 Z M25 85 H35 M55 85 H65 M70 25 H90 M80 15 L90 25 L80 35",
 "Lumos" to "M50 10 V25 M50 75 V90 M10 50 H25 M75 50 H90 M22 22 L33 33 M67 67 L78 78 M22 78 L33 67 M67 33 L78 22 M50 30 Q70 30 70 50 Q70 70 50 70 Q30 70 30 50 Q30 30 50 30 Z",
 "Lumos Maxima" to "M50 5 L60 35 L90 20 L72 45 L98 50 L72 60 L90 85 L60 70 L50 98 L40 70 L10 85 L28 60 L2 50 L28 45 L10 20 L40 35 Z M50 40 L60 50 L50 60 L40 50 Z",
 "Meteolojinx" to "M15 45 Q10 25 35 25 Q50 5 65 25 Q90 25 85 45 Z M35 55 L25 70 M55 55 L45 70 M75 55 L65 70 M50 72 L42 90",
 "Nox" to "M65 12 Q15 20 20 60 Q35 95 80 75 Q45 70 45 40 Q45 25 65 12 Z M75 20 L85 30 M85 20 L75 30",
 "Orchideous" to "M50 55 V90 M50 55 Q10 55 20 30 Q35 20 50 40 Q35 5 55 10 Q75 15 60 40 Q90 20 90 45 Q90 65 50 55 Z M50 75 L25 65 M50 80 L75 70",
 "Pestis Incendium" to "M15 80 Q10 50 35 45 Q20 25 45 10 Q40 45 60 40 Q85 20 85 55 Q95 80 65 90 M35 80 L45 65 L55 80 L65 65",
 "Petrificus Totalus" to "M40 12 H60 V30 H40 Z M25 35 H75 V65 H60 V90 H40 V65 H25 Z M50 35 V90",
 "Piertotum Locomotor" to "M35 10 H65 V30 H35 Z M25 35 H75 V65 H60 L75 90 M40 65 L25 90 M25 35 L10 60 M75 35 L90 15",
 "Protego" to "M50 10 L82 25 V50 Q80 75 50 90 Q20 75 18 50 V25 Z M50 25 L65 35 V50 Q65 65 50 75 Q35 65 35 50 V35 Z",
 "Quietus" to "M15 40 H30 L50 20 V80 L30 60 H15 Z M65 40 Q75 50 65 60 M80 45 L90 55",
 "Reducto" to "M20 20 H80 V80 H20 Z M50 20 L42 42 L62 55 L50 80 M20 50 L42 42 M62 55 L80 40",
 "Reparo" to "M20 20 H80 V80 H20 Z M50 20 L42 42 L62 55 L50 80 M35 32 L55 38 M48 52 L66 45 M45 70 L65 68",
 "Rictusempra" to "M15 50 Q50 95 85 50 M20 35 Q30 20 40 35 M60 35 Q70 20 80 35 M35 65 H65",
 "Riddikulus" to "M20 70 L50 15 L80 70 Z M10 75 H90 M40 40 L60 55 M60 40 L40 55 M50 15 V5",
 "Salvio Hexia" to "M50 10 L90 30 L80 75 L50 90 L20 75 L10 30 Z M25 50 L42 67 L75 32",
 "Scourgify" to "M25 80 L65 25 M55 15 L80 35 M20 65 L40 80 L25 95 L5 80 Z M15 25 H35 M25 15 V35 M75 65 H95 M85 55 V75",
 "Silencio" to "M15 40 H30 L50 20 V80 L30 60 H15 Z M65 35 L90 65 M90 35 L65 65",
 "Sonorus" to "M10 40 H25 L45 20 V80 L25 60 H10 Z M55 35 Q75 50 55 65 M65 20 Q95 50 65 80",
 "Stupefy" to "M10 50 L40 35 L35 15 L60 40 L90 25 L75 50 L90 75 L60 60 L35 85 L40 65 Z",
 "The Cheering Charm" to "M50 15 Q85 15 85 50 Q85 85 50 85 Q15 85 15 50 Q15 15 50 15 Z M30 55 Q50 80 70 55 M30 35 H38 M62 35 H70",
 "The Force Spell" to "M15 20 Q55 20 55 50 Q55 80 15 80 M35 20 Q75 20 75 50 Q75 80 35 80 M55 20 Q95 20 95 50 Q95 80 55 80",
 "The Pepper-Breath Hex" to "M15 35 Q30 20 45 35 L60 50 L45 65 Q30 80 15 65 M60 40 L80 25 M65 50 H95 M60 60 L80 75",
 "The Sleeping Charm" to "M60 12 Q15 20 20 60 Q35 95 80 75 Q45 70 45 40 Q45 25 60 12 Z M65 15 H90 L65 40 H90",
 "Ventus" to "M10 35 H70 Q95 35 85 15 Q75 5 65 20 M10 50 H85 M10 65 H60 Q85 65 75 85 Q65 95 55 80",
 "Verdimillious" to "M50 10 L58 40 L90 50 L58 60 L50 90 L42 60 L10 50 L42 40 Z M15 15 L30 30 M70 70 L85 85",
 "Wingardium Leviosa" to "M20 80 Q35 25 80 10 Q85 55 45 65 L20 80 M35 65 L70 25 M15 90 H85"
)
@Composable
private fun SpellEmblem(name:String,category:String,modifier:Modifier=Modifier){
 val path=remember(name){androidx.compose.ui.graphics.vector.PathParser().parsePathString(SpellArtwork.getValue(name)).toPath()}
 val tint=when(category){"Curse"->Color(0xFFFF816D);"Jinx"->Color(0xFFBDA0FF);"Hex"->Color(0xFFF0A4C8);"Spell"->Color(0xFF83D8FF);else->ArcaneGold}
 Canvas(modifier){
  val r=size.minDimension/2f
  drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=0.23f),Color(0xFF100D19)),radius=r),radius=r)
  drawCircle(tint.copy(alpha=0.55f),radius=r*0.94f,style=Stroke(1.dp.toPx()))
  drawCircle(tint.copy(alpha=0.18f),radius=r*0.82f,style=Stroke(1.dp.toPx()))
  val scale=size.minDimension*0.70f/100f
  withTransform({translate(center.x-50f*scale,center.y-50f*scale);scale(scale,scale,pivot=Offset.Zero)}){
   drawPath(path,tint.copy(alpha=0.18f),style=Stroke(width=8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
   drawPath(path,tint,style=Stroke(width=2.8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
  }
 }
}


private data class CastVisual(val spell:String?,val mastered:Boolean=false,val revision:Long=0)
@Composable
private fun CastOutcome(visual:CastVisual){
 val progress=remember(visual.revision){androidx.compose.animation.core.Animatable(0f)}
 LaunchedEffect(visual.revision){progress.animateTo(1f,androidx.compose.animation.core.tween(1600,easing=androidx.compose.animation.core.LinearEasing))}
 val entry=visual.spell?.let{SpellCatalog.find(it)}
 val tint=when(entry?.name){
  "Incendio","Confringo","Pestis Incendium"->Color(0xFFFF8B46)
  "Glacius","Aguamenti"->Color(0xFF83D8FF)
  "Herbivicus","Verdimillious"->Color(0xFF91D9A2)
  "Expecto Patronum","Protego"->Color(0xFFB9DFFF)
  "Nox"->Color(0xFFBDA0FF)
  null->Color(0xFFD96577)
  else->ArcaneGold
 }
 Box(Modifier.fillMaxWidth().height(172.dp).background(Color(0xFF100D19),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){
  Canvas(Modifier.fillMaxSize()){
   val p=progress.value
   val r=size.minDimension*0.43f
   val fade=(1f-p).coerceIn(0f,1f)
   drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=0.18f+fade*0.24f),Color.Transparent),radius=r),radius=r)
   for(i in 0 until 3){
    val phase=(p+i*0.22f).coerceIn(0f,1f)
    drawCircle(tint.copy(alpha=(1f-phase)*0.45f),radius=r*(0.2f+phase*0.8f),style=Stroke(2.dp.toPx()))
   }
   for(i in 0 until 36){
    val angle=i*2.39996323
    val distance=r*(0.15f+p*0.85f)*(0.45f+(i%7)*0.08f)
    val pt=center+Offset((kotlin.math.cos(angle)*distance).toFloat(),(kotlin.math.sin(angle)*distance).toFloat())
    drawCircle(tint.copy(alpha=fade*(0.4f+i%4*0.15f)),radius=(1f+i%3).dp.toPx(),center=pt)
   }
  }
  Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
   if(entry!=null)SpellEmblem(entry.name,entry.category,Modifier.size(88.dp))
   else Text("×",color=tint,fontSize=48.sp)
   Text(if(visual.mastered)"SPELL MASTERED" else if(entry!=null)"SPELL RECOGNIZED" else "NO MATCH",color=tint,style=MaterialTheme.typography.labelMedium,letterSpacing=1.sp)
   Text(entry?.name?:"Try the movement again",color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.titleMedium)
  }
 }
}


private val ArcaneNavigationPaths=mapOf(
 "Home" to "M12 45 L50 12 L88 45 M22 39 V86 H78 V39 M40 86 V60 H60 V86 M50 22 V38",
 "Devices" to "M18 83 L75 26 M13 78 L23 88 M69 20 L81 32 M77 8 V18 M87 18 H97 M87 8 L94 1 M45 18 L50 28 L60 33 L50 38 L45 48 L40 38 L30 33 L40 28 Z",
 "Spells" to "M50 25 Q32 12 10 20 V78 Q32 70 50 84 Q68 70 90 78 V20 Q68 12 50 25 Z M50 25 V84 M20 34 Q33 30 41 38 M20 48 Q33 44 41 52 M60 38 Q70 30 80 34 M60 52 Q70 44 80 48",
 "Duel" to "M17 13 L78 74 M83 13 L22 74 M12 8 L17 25 L29 13 Z M88 8 L83 25 L71 13 Z M65 76 L80 61 M20 61 L35 76 M78 74 L88 84 M22 74 L12 84"
)
@Composable
private fun ArcaneNavIcon(destination:String,selected:Boolean){
 val path=remember(destination){androidx.compose.ui.graphics.vector.PathParser().parsePathString(ArcaneNavigationPaths.getValue(destination)).toPath()}
 val tint=if(selected)ArcaneGold else Color(0xFFB4A6C5)
 Canvas(Modifier.size(32.dp)){
  val scale=size.minDimension/100f
  if(selected)drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=0.22f),Color.Transparent),radius=size.minDimension/2),radius=size.minDimension/2)
  withTransform({scale(scale,scale,pivot=Offset.Zero)}){
   if(selected)drawPath(path,tint.copy(alpha=0.2f),style=Stroke(9f,cap=StrokeCap.Round,join=StrokeJoin.Round))
   drawPath(path,tint,style=Stroke(4f,cap=StrokeCap.Round,join=StrokeJoin.Round))
  }
 }
}


private val HouseEmblems=mapOf(
 WizardHouse.NONE to "M50 8 L60 38 L92 50 L60 62 L50 92 L40 62 L8 50 L40 38 Z",
 WizardHouse.GRYFFINDOR to "M22 82 L28 55 L18 38 L32 18 L48 25 L62 12 L82 30 L78 49 L64 56 L70 80 L50 72 L35 90 Z M38 40 L45 43 M62 40 L55 43 M43 58 L50 64 L57 58",
 WizardHouse.HUFFLEPUFF to "M15 50 Q15 22 50 18 Q85 22 85 50 L74 77 L50 90 L26 77 Z M32 25 L42 65 L50 78 L58 65 L68 25 M28 48 L38 52 M62 52 L72 48",
 WizardHouse.RAVENCLAW to "M50 78 L12 28 L37 39 L50 15 L63 39 L88 28 L50 78 Z M50 78 L50 92 M24 44 L42 54 M76 44 L58 54 M50 15 L58 22 L50 30",
 WizardHouse.SLYTHERIN to "M72 18 Q28 5 25 35 Q25 55 60 48 Q85 45 78 67 Q70 92 32 82 L20 72 M72 18 L88 23 L76 30 Z M78 22 L80 22"
)
@Composable
private fun HouseInsignia(house:WizardHouse,modifier:Modifier=Modifier){
 val emblem=remember(house){androidx.compose.ui.graphics.vector.PathParser().parsePathString(HouseEmblems.getValue(house)).toPath()}
 val tint=Color(android.graphics.Color.parseColor("#"+house.color))
 Canvas(modifier){
  val r=size.minDimension*0.48f
  drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=0.65f),ArcaneInk),radius=r),radius=r)
  drawCircle(ArcaneGold.copy(alpha=0.75f),radius=r,style=Stroke(1.dp.toPx()))
  drawCircle(ArcaneGold.copy(alpha=0.3f),radius=r*0.87f,style=Stroke(1.dp.toPx()))
  val factor=size.minDimension*0.65f/100f
  withTransform({translate(center.x-50f*factor,center.y-50f*factor);scale(factor,factor,pivot=Offset.Zero)}){
   drawPath(emblem,ArcaneGold.copy(alpha=0.18f),style=Stroke(9f,cap=StrokeCap.Round,join=StrokeJoin.Round))
   drawPath(emblem,ArcaneGold,style=Stroke(3f,cap=StrokeCap.Round,join=StrokeJoin.Round))
  }
 }
}


@Composable
private fun DuelArena(state:DuelState,spell:String?){
 val pulse=remember(state){androidx.compose.animation.core.Animatable(0f)}
 LaunchedEffect(state){if(state.turn>0)pulse.animateTo(1f,androidx.compose.animation.core.tween(1000))}
 val tint=when{state.outcome==DuelOutcome.VICTORY->ArcaneGold;state.outcome==DuelOutcome.DEFEAT->Color(0xFFD96577);spell=="Incendio"->Color(0xFFFF8B46);spell=="Protego"->Color(0xFF83D8FF);spell=="Wingardium Leviosa"->Color(0xFFBDA0FF);else->Color(0xFFD96577)}
 Box(Modifier.fillMaxWidth().height(210.dp).background(Color(0xFF100D19),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){
  Canvas(Modifier.fillMaxSize()){
   val w=size.width;val h=size.height
   drawRect(Brush.verticalGradient(listOf(Color(0xFF30223F),Color(0xFF100D19),Color(0xFF20172B))))
   for(i in 0..4){
    val x=w*(i+0.5f)/5
    val arch=androidx.compose.ui.graphics.Path().apply{moveTo(x-w*0.085f,h*0.68f);lineTo(x-w*0.085f,h*0.30f);quadraticBezierTo(x-w*0.085f,h*0.16f,x,h*0.08f);quadraticBezierTo(x+w*0.085f,h*0.16f,x+w*0.085f,h*0.30f);lineTo(x+w*0.085f,h*0.68f)}
    drawPath(arch,Color(0xFF594263),style=Stroke(2.dp.toPx()))
    drawLine(Color(0xFF49344F),Offset(x,h*0.12f),Offset(x,h*0.68f),strokeWidth=1.dp.toPx())
   }
   for(i in 0..6)drawLine(Color(0xFF594263).copy(alpha=0.45f),Offset(w*0.5f,h*0.66f),Offset(w*i/6f,h),strokeWidth=1.dp.toPx())
   for(i in 1..4)drawLine(Color(0xFF594263).copy(alpha=0.45f),Offset(0f,h*(0.66f+i*0.08f)),Offset(w,h*(0.66f+i*0.08f)),strokeWidth=1.dp.toPx())
   val p=pulse.value
   if(state.turn>0){
    val origin=Offset(w*0.24f,h*0.58f)
    val target=Offset(w*0.76f,h*0.58f)
    val tip=if(spell=="Protego")origin else if(spell==null)target+(origin-target)*p else origin+(target-origin)*p
    val radius=h*(0.10f+p*0.16f)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=(1f-p)*0.7f),Color.Transparent),center=tip,radius=radius),radius=radius,center=tip)
    if(spell=="Protego")drawCircle(tint.copy(alpha=(1f-p)*0.8f),radius=radius,center=origin,style=Stroke(3.dp.toPx()))
    else drawLine(tint.copy(alpha=(1f-p)*0.8f),if(spell==null)target else origin,tip,strokeWidth=4.dp.toPx(),cap=StrokeCap.Round)
    for(i in 0 until 24){
     val angle=i*2.39996323
     val distance=radius*(0.35f+(i%5)*0.14f)
     drawCircle(tint.copy(alpha=(1f-p)*0.8f),radius=2.dp.toPx(),center=tip+Offset((kotlin.math.cos(angle)*distance).toFloat(),(kotlin.math.sin(angle)*distance).toFloat()))
    }
   }
  }
  Column(horizontalAlignment=Alignment.CenterHorizontally){
   ArcaneSigil(Modifier.size(104.dp))
   Text(when(state.outcome){DuelOutcome.ACTIVE->if(state.turn==0)"VS" else spell?:"Missed cast";DuelOutcome.VICTORY->"VICTORY";DuelOutcome.DEFEAT->"DEFEAT"},color=tint,style=MaterialTheme.typography.titleLarge,fontFamily=FontFamily.Serif)
  }
 }
}


@Composable
private fun DevicePortrait(box:Boolean,ready:Boolean,connecting:Boolean){
 val tint=if(ready)Color(0xFF9DD8BE) else ArcaneGold
 val aura by animateFloatAsState(if(ready)1f else if(connecting)0.65f else 0.2f,label="device illumination")
 Canvas(Modifier.size(88.dp)){
  val r=size.minDimension*0.46f
  drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=aura*0.22f),Color.Transparent),radius=r),radius=r)
  drawCircle(tint.copy(alpha=aura*0.5f),radius=r,style=Stroke(1.dp.toPx()))
  val path=androidx.compose.ui.graphics.vector.PathParser().parsePathString(if(box)"M12 38 L50 20 L88 38 V72 L50 90 L12 72 Z M12 38 L50 56 L88 38 M50 56 V90 M40 51 L40 63 L60 54 V42" else "M16 84 L23 89 L82 18 L85 9 L76 14 Z M24 74 L31 80 M30 66 L37 72 M36 59 L43 65").toPath()
  val factor=size.minDimension*0.76f/100f
  withTransform({translate(center.x-50f*factor,center.y-50f*factor);scale(factor,factor,pivot=Offset.Zero)}){
   drawPath(path,tint.copy(alpha=aura*0.25f),style=Stroke(8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
   drawPath(path,tint,style=Stroke(2.8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
  }
 }
}
@Composable
private fun DeviceConnectionCard(title:String,detail:String,ready:Boolean,battery:Int?,box:Boolean=false){
 val connecting=!ready&&(detail.startsWith("Connecting")||detail.startsWith("Connected;")||detail.startsWith("Discovered "))
 val tint=if(ready)Color(0xFF9DD8BE) else if(connecting)ArcaneGold else MaterialTheme.colorScheme.onSurfaceVariant
 OutlinedCard(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.outlinedCardColors(containerColor=Color(0xFF191422)),border=androidx.compose.foundation.BorderStroke(1.dp,tint.copy(alpha=0.35f))){
  Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   DevicePortrait(box,ready,connecting)
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Text(title,style=MaterialTheme.typography.titleMedium,color=ArcaneGold)
    Text(if(ready)"CONNECTED" else if(connecting)"CONNECTING" else "NOT READY",style=MaterialTheme.typography.labelSmall,color=tint)
    Text(detail,style=MaterialTheme.typography.bodySmall)
    if(connecting)LinearProgressIndicator(modifier=Modifier.fillMaxWidth(),color=tint)
    if(battery!=null&&battery in 0..100){
     Text("Battery • $battery%",style=MaterialTheme.typography.labelSmall)
     LinearProgressIndicator(progress={battery/100f},modifier=Modifier.fillMaxWidth(),color=if(battery<=15)Color(0xFFD96577) else tint)
    }else Text("Battery unavailable",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
 }
}

private val SpellLore=mapOf(
 "Aberto" to "Opens closed objects.",
 "Accio" to "Summons an object toward the caster.",
 "Aguamenti" to "Conjures water.",
 "Alohomora" to "Unlocks doors and locks.",
 "Appare Vestigium" to "Reveals traces of magical activity.",
 "Arania Exumai" to "Repels spiders.",
 "Ascendio" to "Propels the caster upward.",
 "Bombarda" to "Creates a blasting effect.",
 "Brachiabindo" to "Binds the target's arms.",
 "Cantis" to "Compels singing.",
 "Colloportus" to "Seals a door.",
 "Colloshoo" to "Sticks shoes to the floor.",
 "Colovaria" to "Changes an object's color.",
 "Confringo" to "Produces an explosive effect.",
 "Confundo" to "Confuses a target.",
 "Depulso" to "Pushes objects away.",
 "Descendo" to "Moves objects downward.",
 "Evanesco" to "Makes an object vanish.",
 "Everte Statum" to "Throws a target backward.",
 "Expecto Patronum" to "Conjures a protective guardian.",
 "Expelliarmus" to "Disarms an opponent.",
 "Expulso" to "Creates an explosive force.",
 "Finestra" to "Breaks glass.",
 "Finite" to "Ends an active spell.",
 "Flagrate" to "Draws fiery markings.",
 "Flipendo" to "Knocks a target backward.",
 "Fulgari" to "Conjures magical restraints.",
 "Glacius" to "Freezes a target.",
 "Herbivicus" to "Encourages plant growth.",
 "Immobulus" to "Immobilizes a target.",
 "Impedimenta" to "Slows or obstructs movement.",
 "Incarcerous" to "Conjures ropes.",
 "Incendio" to "Conjures fire.",
 "Langlock" to "Sticks the tongue to the roof of the mouth.",
 "Locomotor" to "Moves an object under magical control.",
 "Lumos" to "Creates light.",
 "Lumos Maxima" to "Produces a stronger light.",
 "Meteolojinx" to "Associated with magical weather effects.",
 "Nox" to "Extinguishes wand light.",
 "Orchideous" to "Conjures flowers.",
 "Pestis Incendium" to "Associated with a fiery curse.",
 "Petrificus Totalus" to "Temporarily binds the entire body.",
 "Piertotum Locomotor" to "Animates statues and other objects.",
 "Protego" to "Creates a protective shield.",
 "Quietus" to "Reduces magically amplified sound.",
 "Reducto" to "Breaks solid objects apart.",
 "Reparo" to "Repairs damaged objects.",
 "Rictusempra" to "Produces a tickling effect.",
 "Riddikulus" to "Transforms a frightening boggart into something amusing.",
 "Salvio Hexia" to "Provides protection against hexes.",
 "Scourgify" to "Cleans objects.",
 "Silencio" to "Silences a target.",
 "Sonorus" to "Amplifies sound.",
 "Stupefy" to "Stuns a target.",
 "The Cheering Charm" to "Encourages cheerfulness.",
 "The Force Spell" to "Associated with magical force.",
 "The Pepper-Breath Hex" to "Produces fiery breath.",
 "The Sleeping Charm" to "Induces sleep.",
 "Ventus" to "Conjures wind.",
 "Verdimillious" to "Produces red sparks.",
 "Wingardium Leviosa" to "Levitates an object."
)

class MainActivity : ComponentActivity() {
 private lateinit var secureLighting:SecureLightingStore
 private var wandColor by mutableStateOf(0x003060)
 private lateinit var settings:LocalSettings
 private var colorRevision by mutableStateOf(0)
 private val wandColors=listOf("Blue" to 0x003060,"Red" to 0x600000,"Green" to 0x006000,"Gold" to 0x604800,"Purple" to 0x480060,"White" to 0x606060)
 private fun changeWandColor(rgb:Int){
  val beforeOne=transport.ambientColor
  val beforeTwo=secondTransport.ambientColor
  applyWandColor(rgb)
  if(hardwareEffects){
   if(beforeOne!=transport.ambientColor)transport.previewAmbientColor()
   if(beforeTwo!=secondTransport.ambientColor)secondTransport.previewAmbientColor()
  }
 }
 private fun applyWandColor(rgb:Int){
  wandColor=rgb
  transport.ambientColor=playerWands.address(WandPlayer.ONE)?.let{settings.individualColor(it)}?:rgb
  secondTransport.ambientColor=playerWands.address(WandPlayer.TWO)?.let{settings.individualColor(it)}?:rgb
  colorRevision++
 }
 private var savedLightingStatus by mutableStateOf("")
 private fun saveLighting(){
  savedLightingStatus=if(runCatching{secureLighting.save(SavedLighting(gatewayEndpoint,gatewayEntity,gatewayToken))}.isSuccess)"Encrypted configuration saved" else "Could not save configuration"
 }
 private fun clearLighting(){
  invalidateGateway();gatewayEndpoint="";gatewayEntity="";gatewayToken=""
  savedLightingStatus=if(runCatching{secureLighting.clear()}.isSuccess)"Saved configuration removed" else "Could not remove saved configuration"
 }
 private var gatewayEndpoint by mutableStateOf("")
 private var gatewayEntity by mutableStateOf("")
 private var gatewayToken by mutableStateOf("")
 private var gatewayEnabled by mutableStateOf(false)
 private var gatewayBusy by mutableStateOf(false)
 private var gatewayVerified by mutableStateOf(false)
 private val gatewayWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private fun gatewayRequest(rule:LightingRule?=null){
  if(gatewayBusy||rule!=null&&(!gatewayEnabled||!gatewayVerified))return
  val gateway=runCatching{LightingGateway(gatewayEndpoint,gatewayEntity)}.getOrNull()
  val token=gatewayToken
  if(gateway==null||token.isBlank()){lightingStatus="Enter valid HTTPS endpoint, light entity and token";return}
  gatewayBusy=true
  gatewayWorker.execute{
   val ok=runCatching{gateway.request(token,rule)}.getOrDefault(false)
   handler.post{gatewayBusy=false;if(rule==null)gatewayVerified=ok;if(!ok){gatewayEnabled=false;gatewayVerified=false};lightingStatus=if(ok){if(rule==null)"Gateway connection verified" else "Lighting command accepted"}else "Gateway request failed"}
  }
 }
 private fun invalidateGateway(){gatewayEnabled=false;gatewayVerified=false}
 private var lightingEnabled by mutableStateOf(false)
 private var lightingStatus by mutableStateOf("Preview only; no device connected")
 private var lightingPreview by mutableStateOf(false)
 private fun previewLighting(name:String){
  val action=LightingRules.defaults(lightingEnabled).action(name)?:return
  lightingPreview=action.on
  lightingStatus="Preview: "+action.spell+" → "+(if(action.on)"Lights on" else "Lights off")
 }
 private lateinit var transport: AndroidBleTransport
 private var localDuel by mutableStateOf<LocalDuel?>(null)
 private var localPhysical by mutableStateOf(false)
 private var localRounds by mutableStateOf(0)
 private val localMatchFinished get()=localOne>=3||localTwo>=3||localRounds>=9
 private var localOne by mutableStateOf(0)
 private var localTwo by mutableStateOf(0)
 private fun localCast(player:WandPlayer,name:String?){
  val before=localDuel?:return
  val after=before.cast(player,name,challengeNow())
  if(!before.finished&&after.finished){localRounds++;if(after.winner==WandPlayer.ONE)localOne++;if(after.winner==WandPlayer.TWO)localTwo++}
  localDuel=after
 }
 private lateinit var secondTransport:AndroidBleTransport
 private var secondStatus by mutableStateOf("Second wand not connected")
 private var secondBattery by mutableStateOf<Int?>(null)
 private var secondSpell by mutableStateOf("None")
 private lateinit var secondGesture:CastingSession
 private val secondSequence=MotionSequenceGate()
 private var secondPackets by mutableStateOf(0L)
 private var secondMotion by mutableStateOf(false)
 private var primaryMotion by mutableStateOf(false)
 private val secondTimeout=Runnable{if(::secondTransport.isInitialized)secondTransport.stopCastingGlow();if(::secondGesture.isInitialized)secondGesture.timeout()}
 private var secondHeld=false
 private val secondFlush=Runnable{if(::secondGesture.isInitialized)secondGesture.flush()}
 private fun resetSecond(){if(::secondTransport.isInitialized)secondTransport.stopCastingGlow();handler.removeCallbacks(secondTimeout);secondHeld=false;handler.removeCallbacks(secondFlush);if(::secondGesture.isInitialized)secondGesture.reset();secondSequence.reset();secondPackets=0}
 private fun receiveSecond(event:WandEvent){
  if(event is WandEvent.Motion){
   if(secondSequence.accept(event.sequence)==null)return
   secondPackets++
  }
  secondGesture.accept(event)
  if(event is WandEvent.Touch){if(event.mask==15&&!secondHeld){secondTransport.interruptWelcome();secondHeld=true;if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))secondTransport.startCastingGlow();handler.postDelayed(secondTimeout,8000)}else if(event.mask!=15){secondHeld=false;secondTransport.stopCastingGlow();handler.removeCallbacks(secondTimeout)};handler.removeCallbacks(secondFlush);if(event.mask!=15)handler.postDelayed(secondFlush,350)}
 }
 private val playerWands=PlayerWands{player,event->
  if(player==WandPlayer.ONE)receiveEvent(event)
  else receiveSecond(event)
 }
 private lateinit var boxTransport: AndroidBleTransport
 private var boxStatus by mutableStateOf("Box not connected")
 private var boxBattery by mutableStateOf<Int?>(null)
 private lateinit var training: Training
 private lateinit var physicalPractice:PhysicalPractice
 private lateinit var activityStats:LocalActivityStats
 private var statsRevision by mutableStateOf(0)
 private fun recordQuick(before:QuickDraw?,after:QuickDraw?){
  if(before!=null&&before.result==null&&after?.result!=null){activityStats.save(quickPhysical,activityStats.load(quickPhysical).duel(after.result));statsRevision++}
 }
 private fun updateQuick(after:QuickDraw?){recordQuick(quickDraw,after);quickDraw=after}
 private var challengeRecorded=false
 private fun recordChallenge(now:Long){
  val c=challenge?:return
  if(!challengeRecorded&&c.finished(now)){challengeRecorded=true;activityStats.save(challengePhysical,activityStats.load(challengePhysical).challenge(c));statsRevision++}
 }
 private var quickDraw by mutableStateOf<QuickDraw?>(null)
 private var quickPhysical by mutableStateOf(false)
 private fun quickCast(name:String?){updateQuick(quickDraw?.cast(name,challengeNow()))}
 private var challenge by mutableStateOf<CastingChallenge?>(null)
 private var challengePhysical by mutableStateOf(false)
 private fun challengeNow()=android.os.SystemClock.elapsedRealtime()
 private fun submitChallenge(name:String?){challenge=challenge?.submit(name,challengeNow());recordChallenge(challengeNow())}
 private var practiceTarget by mutableStateOf<String?>(null)
 private var practiceStatus by mutableStateOf("")
 private var guidedCalibration by mutableStateOf<CalibrationSession?>(null)
 private val calibrationHistory by lazy { CalibrationHistory(getSharedPreferences("calibration_history", MODE_PRIVATE)) }
 private var calibrationHistoryStatus by mutableStateOf("")
 private val calibrationSaveRecovery by lazy { CalibrationCheckpoint(getSharedPreferences("calibration_checkpoint", MODE_PRIVATE), calibrationHistory) }
 private var calibrationSavePending by mutableStateOf(false)
 private val activeCalibrationCheckpoint by lazy { ActiveCalibrationCheckpoint(getSharedPreferences("calibration_active", MODE_PRIVATE)) }
 private var interruptedCalibration by mutableStateOf(false)
 private var activeCheckpointBlocked by mutableStateOf(false)
 private fun resumeInterruptedCalibration(){
  val session=guidedCalibration ?: return
  if(!interruptedCalibration || activeCheckpointBlocked || calibrationSavePending || session.state!=CalibrationSessionState.ACTIVE) return
  if(!activeCalibrationCheckpoint.save(session)){calibrationHistoryStatus="Checkpoint save failed; retry resume";return}
  physicalPractice.arm(session.target);practiceTarget=session.target
  capturedTrace=emptyList();capturedTarget=null
  interruptedCalibration=false;progressRevision++
 }
 private fun retryCalibrationSave(){
  val saved=calibrationSaveRecovery.retry()
  calibrationSavePending=calibrationSaveRecovery.hasPending
  calibrationHistoryStatus=if(saved) "Calibration saved locally" else "Calibration history save failed; retry available"
  progressRevision++
 }
 private var calibrationExportStatus by mutableStateOf("")
 private val calibrationExporter=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
  if(uri!=null) calibrationExportStatus=runCatching{
   val integrity=calibrationHistory.integrityStatus()
   check(integrity=="valid"){"Storage integrity: "+integrity}
   val report=CalibrationEvidence.seal(CalibrationEvidence.encode(calibrationHistory.read(),System.currentTimeMillis()))
   check(CalibrationEvidenceValidator.validate(report)){"Evidence validation failed"}
   contentResolver.openOutputStream(uri,"wt")?.use{it.write(report.toByteArray(Charsets.UTF_8))}?:error("Export unavailable")
   "Calibration evidence exported"
  }.getOrElse{"Calibration export failed: "+(it.message?:"unknown error")}
  else calibrationExportStatus="Calibration export cancelled"
 }
 private fun cancelCalibrationPractice(explicitDiscard:Boolean=false){
  if(!CalibrationLifecyclePolicy.mayDiscard(explicitDiscard,activeCheckpointBlocked,interruptedCalibration,calibrationSavePending)){
   physicalPractice.cancel();practiceTarget=null;progressRevision++;return
  }
  guidedCalibration?.cancel()
  interruptedCalibration=false
  activeCheckpointBlocked=!activeCalibrationCheckpoint.clear()
  if(activeCheckpointBlocked) calibrationHistoryStatus="Active checkpoint cleanup failed"
  physicalPractice.cancel();practiceTarget=null;progressRevision++
 }
 private fun startGuidedCalibration(name:String){
  if(calibrationSavePending || activeCheckpointBlocked || interruptedCalibration) return
  cancelCalibrationPractice()
  if(activeCheckpointBlocked) return
  guidedCalibration=CalibrationSession.start(name)
  if(!activeCalibrationCheckpoint.save(requireNotNull(guidedCalibration))){
   interruptedCalibration=true;calibrationHistoryStatus="Active checkpoint save failed; retry resume";return
  }
  physicalPractice.arm(name);practiceTarget=name
  capturedTrace=emptyList();capturedTarget=null
  recognitionDetail="Awaiting cast";practiceStatus="Guided calibration started"
 }
 private var progressRevision by mutableStateOf(0)
 private fun finishPractice(match:SpellMatch?){
  val result=physicalPractice.finish(match)
  val newlyMastered=match?.let{training.creditRecognized(it,result?.takeIf{r->r.success}?.target)}?:false
  if(match!=null||result!=null)progressRevision++
  if(result==null){if(newlyMastered)queueCelebration();return}
  practiceTarget=null
  practiceStatus=result.target+": "+(if(result.success)"Recognized" else "Not recognized as target")+" • mastery "+result.stats.successes.coerceAtMost(10)+"/10"
  guidedCalibration?.let{session->
   if(session.record(result)){
    if(session.state==CalibrationSessionState.ACTIVE){
     if(!activeCalibrationCheckpoint.save(session)){
      interruptedCalibration=true;calibrationHistoryStatus="Active checkpoint save failed; retry resume";return
     }
     physicalPractice.arm(session.target);practiceTarget=session.target
    } else if(session.state==CalibrationSessionState.COMPLETED){
     val saved=calibrationSaveRecovery.submit(session,System.currentTimeMillis())
     if(saved && !activeCalibrationCheckpoint.clear()){activeCheckpointBlocked=true}
     calibrationSavePending=calibrationSaveRecovery.hasPending
     calibrationHistoryStatus=if(saved) "Calibration saved locally" else "Calibration history save failed; retry available"
    }
   }
  }
  if(newlyMastered||result.masteryAdvanced&&result.stats.mastered)queueCelebration()
  else if(match==null)playEvent(MagicEvent.MISHAP)
 }
 private lateinit var wizardStore:LocalWizardStore
 private var wizard by mutableStateOf(WizardProfile())
 private var wizardStatus by mutableStateOf("")
 private var audio: AudioTrack?=null
 private lateinit var mediaStore:LocalMediaStore
 private var mediaPlayer:android.media.MediaPlayer?=null
 private var mediaTarget:String?=null
 private var mediaKind=SpellMediaKind.AUDIO
 private var mediaStatus by mutableStateOf("")
 private var playbackRevision by mutableStateOf(0L)
 private var videoFile by mutableStateOf<String?>(null)
 private fun showPayoff(file:String?){playbackRevision++;videoFile=file}
 private val pendingPayoffs=ArrayDeque<String>()
 private fun closePayoff(){pendingPayoffs.clear();showPayoff(null)}
 private fun advancePayoff(){showPayoff(pendingPayoffs.removeFirstOrNull())}
 private fun queueCelebration(){
  castVisual?.let{if(it.spell!=null)castVisual=it.copy(mastered=true,revision=it.revision+1L)}
  if(!autoVideo)return
  val file=mediaStore.eventFile(MagicEvent.CELEBRATION)?.absolutePath?:return
  if(videoFile==null)showPayoff(file)
  else if(videoFile!=file&&file !in pendingPayoffs)pendingPayoffs.addLast(file)
 }
 private var autoVideo by mutableStateOf(false)
 private var mediaBusy by mutableStateOf(false)
 private val mediaWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
 private val mediaPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  val name=mediaTarget
  val kind=mediaKind
  if(uri!=null&&name!=null&&!mediaBusy){
   mediaBusy=true;mediaStatus="Importing media"
   mediaWorker.execute{
    val result=try{mediaStore.import(name,kind,uri);"Imported "+name+" "+kind.name}catch(e:Exception){"Media import rejected"}
    runOnUiThread{if(!isDestroyed){mediaBusy=false;mediaStatus=result}}
   }
  }
 }
 private val bulkMediaPicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  if(uris.isNotEmpty()&&!mediaBusy){
   mediaBusy=true;mediaStatus="Importing media pack"
   mediaWorker.execute{
    var accepted=0;var unmatched=0;var rejected=0
    for(uri in uris.take(512)){
     try{
      val filename=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{cursor->if(cursor.moveToFirst())cursor.getString(0) else null}
      if(filename!=null&&EventMedia.match(filename)!=null){mediaStore.importEvent(filename,uri);accepted++;continue}
      if(filename!=null&&PatronusMedia.guardian(filename)!=null){mediaStore.importPatronus(filename,uri);accepted++;continue}
      val match=filename?.let{MediaFilename.match(it)}
      if(match==null){unmatched++;continue}
      mediaStore.import(match.spell,match.kind,uri);accepted++
     }catch(e:Exception){rejected++}
    }
    runOnUiThread{if(!isDestroyed){mediaBusy=false;mediaStatus="Imported "+accepted+"; unmatched "+unmatched+"; rejected "+rejected+"; beyond limit "+(uris.size-512).coerceAtLeast(0)}}
   }
  }
 }
 private var movementPlayer:android.media.MediaPlayer?=null
 private var castingTouch=false
 private var wandReady by mutableStateOf(false)
 private var secondReady by mutableStateOf(false)
 private fun stopMovement(){if(::transport.isInitialized)transport.stopCastingGlow();movementPlayer?.release();movementPlayer=null;castingTouch=false}
 private fun startMovement(){
  if(castingTouch||!wandReady||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return
  closePayoff()
  castingTouch=true
  if(hardwareEffects)transport.startCastingGlow()
  val file=mediaStore.eventFile(MagicEvent.WAND_MOVEMENT)?:return
  try{
   val player=android.media.MediaPlayer();movementPlayer=player
   player.setDataSource(file.absolutePath);player.isLooping=true
   player.setOnPreparedListener{if(movementPlayer===it&&castingTouch)it.start()}
   player.setOnErrorListener{p,_,_->if(movementPlayer===p){p.release();movementPlayer=null};true}
   player.prepareAsync()
  }catch(e:Exception){movementPlayer?.release();movementPlayer=null}
 }
 private fun wandStatus(value:String){
  if(value.startsWith("Scan")||value=="Bluetooth permissions required"||value=="Bluetooth unavailable or disabled"){
   discoveryStatus=value
   return
  }
  status=value
  if(value=="Live notifications enabled"&&!wandReady){
   wandReady=true
   if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))transport.playWelcome()
   if(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))playEvent(MagicEvent.WAND_AWAKE)
   primaryMotion=transport.startMotion()
  }
  if(value.startsWith("Motion interrupted"))resetMotion()
  if(value.startsWith("Disconnected")||value.startsWith("BLE write")||value=="BLE command rejected"||value.startsWith("Connection failed")||value=="Connection unavailable"||value=="Connection rejected"){
   wandReady=false;primaryMotion=false;battery=null;resetMotion()
  }
 }
 private fun playEvent(event:MagicEvent){
  val file=mediaStore.eventFile(event)?:return
  if(event.kind==SpellMediaKind.VIDEO){if(autoVideo){closePayoff();showPayoff(file.absolutePath)};return}
  mediaPlayer?.release();mediaPlayer=null;audio?.release();audio=null
  try{
   val player=android.media.MediaPlayer();mediaPlayer=player
   player.setDataSource(file.absolutePath)
   player.setOnPreparedListener{if(mediaPlayer===it)it.start()}
   player.setOnCompletionListener{if(mediaPlayer===it){it.release();mediaPlayer=null}}
   player.setOnErrorListener{p,_,_->if(mediaPlayer===p){p.release();mediaPlayer=null};true}
   player.prepareAsync()
  }catch(e:Exception){mediaPlayer?.release();mediaPlayer=null}
 }
 private fun playCue(name:String) {
  mediaPlayer?.release();mediaPlayer=null
  val local=mediaStore.files(name,SpellMediaKind.AUDIO).randomOrNull()
  if(local!=null)try{
   audio?.release();audio=null
   val player=android.media.MediaPlayer()
   mediaPlayer=player
   player.setDataSource(local.absolutePath)
   player.setOnPreparedListener{if(mediaPlayer===it)it.start()}
   player.setOnErrorListener{p,_,_->if(mediaPlayer===p){p.release();mediaPlayer=null;playSynth(name)};true}
   player.setOnCompletionListener{p->if(mediaPlayer===p){p.release();mediaPlayer=null}}
   player.prepareAsync()
   return
  }catch(e:Exception){mediaPlayer?.release();mediaPlayer=null}

  playSynth(name)
 }
 private fun playSynth(name:String){
  audio?.release(); audio=null
  val samples=SpellFeedback.pcm(SpellFeedback.cue(name))
  try {
   val track=AudioTrack.Builder()
    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
    .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
    .setBufferSizeInBytes(samples.size*2).setTransferMode(AudioTrack.MODE_STATIC).build()
   audio=track
   if(track.write(samples,0,samples.size)==samples.size) track.play() else {track.release();audio=null}
  } catch(e:RuntimeException) {audio?.release();audio=null}
 }
 private val devices = mutableStateListOf<DiscoveredDevice>()
 private var status by mutableStateOf("Ready to scan")
 private var discoveryStatus by mutableStateOf("")
 private var battery by mutableStateOf<Int?>(null)
 private var motionPackets by mutableStateOf(0L)
 private var motionSamples by mutableStateOf(0L)
 private var missingPackets by mutableStateOf(0L)
 private val lastSequence=MotionSequenceGate()
 private var castVisual by mutableStateOf<CastVisual?>(null)
 private fun showCastVisual(name:String?){castVisual=CastVisual(name,revision=(castVisual?.revision?:0L)+1L)}
 private var lastSpell by mutableStateOf("None")
 private var calibrationQuality by mutableStateOf(CalibrationQuality.WAITING)
 private var calibrationSamples by mutableStateOf(0)
 private var liveTrace by mutableStateOf<List<ReferencePoint>>(emptyList())
 private var touchMask by mutableStateOf(0)
 private lateinit var traceStore:LocalTraceStore
 private var traceLabel by mutableStateOf("Lumos")
 private var traceArmed by mutableStateOf(false)
 private var traceStatus by mutableStateOf("Recording off")
 private var traceCount by mutableStateOf(0)
 private var exportTrace:java.io.File?=null
 private val traceExporter=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
  val file=exportTrace;exportTrace=null
  if(uri!=null&&file!=null)traceStatus=runCatching{contentResolver.openOutputStream(uri)?.use{out->file.inputStream().use{it.copyTo(out)}}?:error("Export unavailable");"Trace exported"}.getOrElse{"Export failed"}
 }
 private var capturedTrace by mutableStateOf<List<ReferencePoint>>(emptyList())
 private var capturedTarget by mutableStateOf<String?>(null)
 private var recognitionReport by mutableStateOf<RecognitionReport?>(null)
 private var recognitionDetail by mutableStateOf("Awaiting cast")
 private lateinit var references:LocalReferenceStore
 private lateinit var gesture:CastingSession
 private val handler=android.os.Handler(android.os.Looper.getMainLooper())
 private val castTimeout=Runnable{if(::gesture.isInitialized){stopMovement();gesture.timeout()}}
 private var primaryHeld=false
 private val flushCast=Runnable{gesture.flush()}
 private lateinit var macroStore:LocalMacroStore
 private var macroFingerprint by mutableStateOf<String?>(null)
 private var macroStatus by mutableStateOf("")
 private val macroPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)try{
   val bytes=contentResolver.openInputStream(uri)?.use{input->
    val output=java.io.ByteArrayOutputStream()
    val buffer=ByteArray(8192)
    while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=2097152);output.write(buffer,0,n)}
    output.toByteArray()
   }?:error("Cannot read file")
   val report=macroStore.importBook(bytes.toString(Charsets.UTF_8))
   macroFingerprint=report.sha256
   macroStatus="Imported "+report.spells+" spells, "+report.variants+" variants; rejected "+report.rejected
  }catch(e:Exception){macroStatus="Import failed; previous library retained"}
 }
 private var boxEffects by mutableStateOf(false)
 private var hardwareEffects by mutableStateOf(false)
 private var effectStatus by mutableStateOf("Hardware playback disabled")
 private fun playSpellPayoff(name:String){
   showCastVisual(name)
   if(autoVideo){
    val payoff=mediaStore.files(name,SpellMediaKind.VIDEO).firstOrNull()?.absolutePath
    val patronus=if(name.equals("Expecto Patronum",true))mediaStore.patronusVideo(wizard.patronus)?.absolutePath else null
    closePayoff()
    if(payoff!=null&&patronus!=null&&patronus!=payoff)pendingPayoffs.addLast(patronus)
    showPayoff(payoff?:patronus)
   }
 }
 private fun failedCastLight(target:AndroidBleTransport){
  showCastVisual(null)
  if(!hardwareEffects)return
  target.playEffect(com.lamontlabs.recaster.ble.CastingLighting.failure())
 }

 private fun playHardware(name:String,target:AndroidBleTransport=transport){
  val steps=macroStore.effect(name,DeviceKind.WAND,wizard.variables())?.takeIf{it.isNotEmpty()}
   ?:SpellCatalog.find(name)?.let{entry->entry.effects.ifEmpty{com.lamontlabs.recaster.ble.CastingLighting.success()}}.orEmpty()
  effectStatus=if(steps.isEmpty()) "No reconstructed effect" else if(target.playEffect(steps)) "Lighting commands queued: "+name else "Wand unavailable or queue busy"
  if(boxEffects)effectStatus+=" • Box: "+playBoxEffect(name)
 }
 private fun playBoxEffect(name:String):String{
  val variables=wizard.variables()
  val box=macroStore.effect(name,DeviceKind.BOX,variables)?:BoxEffects.fromWand(macroStore.effect(name,DeviceKind.WAND,variables)?:SpellCatalog.find(name)?.effects.orEmpty())
  return if(BoxEffects.supports(box)&&boxTransport.playEffect(box))"queued" else "unavailable"
 }
 private var importedNames by mutableStateOf(setOf<String>())
 private var importStatus by mutableStateOf("")
 private var importTarget:String?=null
 private fun reloadReferences(){
  handler.removeCallbacks(flushCast)
  if(::gesture.isInitialized)gesture.reset()
  resetSecond()
  val records=references.records()
  importedNames=records.map{it.name}.toSet()
  val library=GestureLibrary.load(records.associate{it.name to it.path})
  secondGesture=CastingSession(DirectionalMatcher(library)){match->
   secondTransport.stopCastingGlow()
   secondSpell=match.name+" ("+(if(match.firmware)"firmware" else "motion")+")"
   playCue(match.name)
   playSpellPayoff(match.name)
   if(hardwareEffects&&!match.firmware)playHardware(match.name,secondTransport)
   else if(boxEffects)effectStatus="Box: "+playBoxEffect(match.name)
   val newlyMastered=training.creditRecognized(match);progressRevision++
   if(newlyMastered)queueCelebration()
   if(localPhysical&&(match.firmware||primaryMotion&&secondMotion))localCast(WandPlayer.TWO,match.name)
  }
  secondGesture.onUnrecognized={secondTransport.stopCastingGlow();failedCastLight(secondTransport);playEvent(MagicEvent.MISHAP);if(localPhysical&&primaryMotion&&secondMotion)localCast(WandPlayer.TWO,null)}
  gesture=CastingSession(DirectionalMatcher(library)){match->
   recognitionDetail=if(match.firmware)"Firmware recognition" else "Motion similarity: "+(match.similarity*100).toInt()+" / 100 (not probability)"
   lastSpell=match.name+" ("+(if(match.firmware)"firmware" else "motion")+")"
   stopMovement()
   playCue(match.name)
   previewLighting(match.name)
   if(gatewayEnabled&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))LightingRules.defaults(true).action(match.name)?.let{gatewayRequest(it)}
   playSpellPayoff(match.name)
   if(hardwareEffects&&!match.firmware)playHardware(match.name)
   else if(boxEffects)effectStatus="Box: "+playBoxEffect(match.name)
   if(quickPhysical)quickCast(match.name)
   if(challengePhysical)submitChallenge(match.name)
   if(localPhysical&&(match.firmware||primaryMotion&&secondMotion))localCast(WandPlayer.ONE,match.name)
   finishPractice(match)
  }
  gesture.onCalibration={quality,count->calibrationQuality=quality;calibrationSamples=count}
  gesture.onRecognitionReport={recognitionReport=it}
  gesture.onLiveTrace={liveTrace=it}
  gesture.onTrace={points->if(traceArmed){traceArmed=false;traceStatus=runCatching{traceStore.save(PersonalTrace(traceLabel,points.toList()));traceCount=traceStore.files().size;"Recorded "+traceLabel}.getOrElse{"Recording failed or limit reached"}};capturedTrace=runCatching{GestureNormalization.normalize(points)}.getOrDefault(emptyList());capturedTarget=practiceTarget}
  gesture.onInvalidCapture={if(traceArmed){traceArmed=false;traceStatus="Invalid capture; arm again"};recognitionDetail="Insufficient or interrupted motion; no penalty"}
  gesture.onUnrecognized={
   recognitionDetail="Valid motion; no matching spell"
   if(wandReady)failedCastLight(transport)
   if(localPhysical&&primaryMotion&&secondMotion)localCast(WandPlayer.ONE,null)
   if(quickPhysical)quickCast(null)
   if(challengePhysical)submitChallenge(null)
   if(practiceTarget!=null&&practiceTarget in importedNames)finishPractice(null)
   else {practiceStatus="No target reference available; attempt not scored";playEvent(MagicEvent.MISHAP)}
  }
 }
 private var archiveStatus by mutableStateOf("")
 private val archivePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null&&!mediaBusy&&!referenceBusy){
   mediaBusy=true;referenceBusy=true;archiveStatus="Restoring local archive"
   mediaWorker.execute{
    val result=runCatching{
     contentResolver.openInputStream(uri)?.use{input->RestorationArchive.read(input){name,stream->
      fun textFile(limit:Int):String{
       val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
       while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=limit);out.write(buffer,0,n)}
       return out.toString("UTF-8")
      }
      val spell=GestureFilename.match(name)
      val media=MediaFilename.match(name)
      when{
       spell!=null->{references.importSvg(spell,textFile(131072),"Local archive: "+name);true}
       name.equals("spellbook.json",true)->{macroStore.importBook(textFile(2097152));true}
       EventMedia.match(name)!=null->{mediaStore.importEventStream(name){stream};true}
       PatronusMedia.guardian(name)!=null->{mediaStore.importPatronusStream(name){stream};true}
       media!=null->{mediaStore.importStream(media.spell,media.kind){stream};true}
       else->false
      }
     }}?:error("Archive unavailable")
    }
    handler.post{if(!isDestroyed){
     mediaBusy=false;referenceBusy=false;reloadReferences();macroFingerprint=macroStore.fingerprint()
     archiveStatus=result.fold({r->"Imported ${r.accepted}; skipped ${r.skipped}; rejected ${r.rejected}"},{"Import stopped; earlier successful entries retained"})
     mediaStatus=archiveStatus
    }}
   }
  }
 }
 private var referenceBusy by mutableStateOf(false)
 private val bulkReferencePicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  if(uris.isNotEmpty()&&!referenceBusy){
   referenceBusy=true
   mediaWorker.execute{
    var accepted=0;var rejected=0;var unmatched=0
    val seen=mutableSetOf<String>()
    for(uri in uris.take(128)){
     try{
      val filename=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}
      val name=filename?.let{GestureFilename.match(it)}
      if(name==null){unmatched++;continue}
      require(seen.add(name))
      val bytes=contentResolver.openInputStream(uri)?.use{input->
       val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
       while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=131072);out.write(buffer,0,n)}
       out.toByteArray()
      }?:error("Unreadable reference")
      references.importSvg(name,bytes.toString(Charsets.UTF_8),"Local file: "+filename)
      accepted++
     }catch(e:Exception){rejected++}
    }
    handler.post{
     if(!isDestroyed){reloadReferences();referenceBusy=false;importStatus="Imported $accepted • unmatched $unmatched • rejected $rejected • beyond limit "+(uris.size-128).coerceAtLeast(0)}
    }
   }
  }
 }
 private val referencePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  val target=importTarget
  importTarget=null
  if(uri!=null&&target!=null){
   try{
    val bytes=contentResolver.openInputStream(uri)?.use{input->
     val output=java.io.ByteArrayOutputStream()
     val buffer=ByteArray(4096)
     while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=131072);output.write(buffer,0,n)}
     output.toByteArray()
    }?:error("Cannot read file")
    references.importSvg(target,bytes.toString(Charsets.UTF_8),"User-selected local SVG")
    reloadReferences();importStatus="Imported "+target
   }catch(e:Exception){importStatus="Import failed: invalid or unreadable reference"}
  }
 }
 private fun resetMotion(){handler.removeCallbacks(castTimeout);primaryHeld=false;recognitionReport=null;traceArmed=false;touchMask=0;liveTrace=emptyList();if(localPhysical){localDuel=null;localPhysical=false};if(quickPhysical){quickDraw=null;quickPhysical=false};if(challengePhysical){challenge=null;challengePhysical=false};cancelCalibrationPractice();stopMovement();motionPackets=0;motionSamples=0;missingPackets=0;lastSequence.reset();handler.removeCallbacks(flushCast);gesture.reset()}
 private fun receiveEvent(event:WandEvent){
  if(event is WandEvent.Touch){touchMask=event.mask;if(event.mask==15&&!primaryHeld){primaryHeld=true;startMovement();handler.postDelayed(castTimeout,8000)}else if(event.mask!=15){primaryHeld=false;handler.removeCallbacks(castTimeout);stopMovement()}}
  if(event is WandEvent.Motion){
   val missing=lastSequence.accept(event.sequence)?:return
   missingPackets+=missing.toLong()
   motionPackets++
   motionSamples+=event.samples.size.toLong()
  }
  gesture.accept(event)
  if(event is WandEvent.Touch){handler.removeCallbacks(flushCast);if(event.mask!=15)handler.postDelayed(flushCast,350)}
 }
 private val rememberedConnections by lazy { getSharedPreferences("remembered_connections",MODE_PRIVATE) }
 private fun rememberConnection(slot:String,device:DiscoveredDevice){
  rememberedConnections.edit().putString(slot+"_address",device.address).putString(slot+"_name",device.name).apply()
 }
 private fun forgetConnection(slot:String){
  rememberedConnections.edit().remove(slot+"_address").remove(slot+"_name").apply()
 }
 private var autoDiscoverPrimary=true
 private var autoDiscoverBox=true
 private val discoveryTick=object:Runnable{
  override fun run(){
   if(!::transport.isInitialized||!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))return
   if(!transport.hasPermissions())return
   if((autoDiscoverPrimary&&playerWands.address(WandPlayer.ONE)==null)||(autoDiscoverBox&&rememberedConnections.getString("box_address",null)==null)){
    transport.startScan()
    handler.postDelayed(this,10000)
   }
  }
 }
 private fun resumeDiscovery(){handler.removeCallbacks(discoveryTick);handler.post(discoveryTick)}
 private var connectionsRestored=false
 private fun restoreConnections(){
  if(connectionsRestored||!transport.hasPermissions())return
  connectionsRestored=true
  fun read(slot:String,kind:DeviceKind):DiscoveredDevice?{
   val address=rememberedConnections.getString(slot+"_address",null)
   val name=rememberedConnections.getString(slot+"_name",null)
   if(address==null&&name==null)return null
   if(address==null||name==null||!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(address)||classifyDevice(name)!=kind){
    forgetConnection(slot)
    return null
   }
   return DiscoveredDevice(address,name,kind,0)
  }
  read("primary",DeviceKind.WAND)?.let{if(playerWands.assign(WandPlayer.ONE,it)){applyWandColor(wandColor);transport.connect(it)}}
  read("secondary",DeviceKind.WAND)?.let{if(playerWands.assign(WandPlayer.TWO,it)){applyWandColor(wandColor);secondTransport.connect(it)}}
  read("box",DeviceKind.BOX)?.let{autoDiscoverBox=false;boxTransport.connect(it)}
 }
 private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
  if(transport.hasPermissions()){restoreConnections();transport.startScan();resumeDiscovery()} else status="Bluetooth permissions denied"
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  calibrationSavePending=calibrationSaveRecovery.hasPending
  if(calibrationSavePending) retryCalibrationSave()
  if(!calibrationSavePending){
   val restored=activeCalibrationCheckpoint.restore()
   when(CalibrationLifecyclePolicy.recovery(activeCalibrationCheckpoint.exists,restored?.id,
    calibrationHistory.integrityStatus()=="valid",calibrationHistory.read().map{it.id}.toSet(),calibrationSavePending)){
    ActiveRecoveryDecision.NONE -> Unit
    ActiveRecoveryDecision.BLOCK -> activeCheckpointBlocked=true
    ActiveRecoveryDecision.CLEAR_STALE -> activeCheckpointBlocked=!activeCalibrationCheckpoint.clear()
    ActiveRecoveryDecision.RESTORE -> {guidedCalibration=restored;interruptedCalibration=true}
   }
   if(activeCheckpointBlocked) calibrationHistoryStatus="Active checkpoint unavailable; explicit discard required"
  }
  settings=LocalSettings(this);autoVideo=settings.autoVideo;wandColor=settings.wandColor
  secureLighting=SecureLightingStore(this)
  runCatching{secureLighting.load()}.onSuccess{saved->if(saved!=null){gatewayEndpoint=saved.endpoint;gatewayEntity=saved.entity;gatewayToken=saved.token;savedLightingStatus="Encrypted configuration loaded; verification required"}}.onFailure{savedLightingStatus="Saved configuration unavailable; clear and re-enter credentials"}
  traceStore=LocalTraceStore(this);traceCount=traceStore.files().size
  training=Training(LocalProgressStore(this))
  physicalPractice=PhysicalPractice(training)
  activityStats=LocalActivityStats(this);wizardStore=LocalWizardStore(this);wizard=wizardStore.load()
  macroStore=LocalMacroStore(this)
  mediaStore=LocalMediaStore(this)
  macroFingerprint=macroStore.fingerprint()
  references=LocalReferenceStore(this)
  reloadReferences()
  transport=AndroidBleTransport(this,{ device ->
   val index=devices.indexOfFirst { it.address==device.address }
   if(index<0) devices.add(device) else devices[index]=device
   if(autoDiscoverPrimary&&device.kind==DeviceKind.WAND&&playerWands.address(WandPlayer.ONE)==null&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)&&playerWands.assign(WandPlayer.ONE,device)){
    autoDiscoverPrimary=false;wandReady=false;battery=null;resetMotion();rememberConnection("primary",device);applyWandColor(wandColor);transport.connect(device);resumeDiscovery()
   }else if(autoDiscoverBox&&device.kind==DeviceKind.BOX&&rememberedConnections.getString("box_address",null)==null&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)){
    autoDiscoverBox=false;boxBattery=null;rememberConnection("box",device);boxTransport.connect(device)
   }
  },{ wandStatus(it) },{ battery=it },{playerWands.route(WandPlayer.ONE,it)})
  boxTransport=AndroidBleTransport(this,{}, {boxStatus=it;if(it.startsWith("Disconnected"))boxBattery=null},{boxBattery=it})
  secondTransport=AndroidBleTransport(this,{}, {secondStatus=it;if(it=="Live notifications enabled"&&!secondReady){secondReady=true;if(hardwareEffects&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))secondTransport.playWelcome();secondMotion=secondTransport.startMotion()};if(it.startsWith("Motion interrupted")){resetSecond();if(localPhysical){localDuel=null;localPhysical=false}};if(it.startsWith("Disconnected")||it.startsWith("BLE write")||it=="BLE command rejected"||it.startsWith("Connection failed")||it=="Connection unavailable"||it=="Connection rejected"){secondReady=false;if(localPhysical){localDuel=null;localPhysical=false};secondMotion=false;resetSecond();secondBattery=null}},{secondBattery=it},{playerWands.route(WandPlayer.TWO,it)})
  applyWandColor(wandColor)
  restoreConnections()
  setContent {
   MaterialTheme(colorScheme=darkColorScheme(primary=ArcaneGold,onPrimary=Color(0xFF211708),primaryContainer=Color(0xFF49371C),onPrimaryContainer=Color(0xFFFFE7AD),background=Color(0xFF090910),surface=Color(0xFF191622),secondary=Color(0xFFB9A1D0),onSecondary=Color(0xFF251A36),secondaryContainer=Color(0xFF382A4C),onSecondaryContainer=Color(0xFFE9D9FF),onSurface=Color(0xFFF1E8D8),onSurfaceVariant=Color(0xFFC8BED1),outline=Color(0xFF766580),outlineVariant=Color(0xFF44364F)),shapes=Shapes(small=RoundedCornerShape(10.dp),medium=RoundedCornerShape(16.dp),large=RoundedCornerShape(22.dp),extraLarge=RoundedCornerShape(28.dp)),typography=Typography(headlineLarge=TextStyle(fontFamily=FontFamily.Serif,fontSize=32.sp,lineHeight=39.sp),headlineMedium=TextStyle(fontFamily=FontFamily.Serif,fontSize=27.sp,lineHeight=34.sp),headlineSmall=TextStyle(fontFamily=FontFamily.Serif,fontSize=23.sp,lineHeight=30.sp),labelLarge=TextStyle(fontWeight=FontWeight.Medium,fontSize=14.sp,lineHeight=20.sp,letterSpacing=0.5.sp))) {
    Surface(Modifier.fillMaxSize()) {
     Box(Modifier.fillMaxSize()){
     ArcaneBackdrop()
     Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
      val welcomePrefs=remember{getSharedPreferences("welcome_v1",MODE_PRIVATE)}
      var onboarding by rememberSaveable{mutableStateOf(if(welcomePrefs.getBoolean("complete",false)) -1 else 0)}
      var page by rememberSaveable { mutableStateOf("Home") }
      if(onboarding>=0){
       LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
        item{
         Spacer(Modifier.height(20.dp))
         ArcaneSigil(Modifier.size(200.dp))
         Text("R E C A S T E R",style=MaterialTheme.typography.headlineLarge,fontFamily=FontFamily.Serif,color=ArcaneGold)
         Spacer(Modifier.height(12.dp))
         Text("CHAPTER "+(onboarding+1)+" OF 3",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.secondary)
        }
        item{
         Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
          Text(listOf("Magic awaits","Find your magic","Awaken your wand")[onboarding],style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif,color=ArcaneGold)
          Text(listOf("Enter a world of spells, enchantments and discovery.","Create your wizard identity and explore your spellbook at your own pace.","Connect your Magic Caster Wand when it is ready, or explore the spellbook without it.")[onboarding])
          if(onboarding==1){
           OutlinedTextField(value=wizard.name,onValueChange={wizard=wizard.copy(name=it.take(40))},label={Text("Wizard name")},singleLine=true,modifier=Modifier.fillMaxWidth())
           WizardHouse.entries.forEach{house->
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
             RadioButton(selected=wizard.house==house,onClick={wizard=wizard.copy(house=house)})
             Text(house.name.lowercase().replaceFirstChar{it.uppercase()})
            }
           }
          }
          Button(modifier=Modifier.fillMaxWidth(),onClick={
           if(onboarding==1&&!wizardStore.save(wizard)){wizardStatus="Could not save profile"}
           else if(onboarding<2){wizardStatus="";onboarding++}
           else{welcomePrefs.edit().putBoolean("complete",true).apply();onboarding=-1;page="Devices"}
          }){Text(listOf("Enter","Continue","Connect my wand")[onboarding])}
          if(onboarding==1&&wizardStatus.isNotEmpty())Text(wizardStatus)
          if(onboarding==2)OutlinedButton(modifier=Modifier.fillMaxWidth(),onClick={welcomePrefs.edit().putBoolean("complete",true).apply();onboarding=-1;page="Spells"}){Text("Explore without a wand")}
          if(onboarding>0)TextButton(onClick={onboarding--}){Text("Back")}
         }
        }
       }
      }else{
      Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
       Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        ArcaneSigil(Modifier.size(42.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)){
         Text("RECASTER",style=MaterialTheme.typography.headlineSmall,color=ArcaneGold,letterSpacing=1.4.sp)
         Text("YOUR MAGICAL COMPANION",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.secondary,letterSpacing=0.7.sp)
        }
        OutlinedButton(onClick={page="Profile"},contentPadding=PaddingValues(horizontal=12.dp,vertical=6.dp),border=androidx.compose.foundation.BorderStroke(1.dp,ArcaneGold.copy(alpha=0.4f))){Text("Wizard")}
       }
       Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent,ArcaneGold.copy(alpha=0.55f),Color.Transparent))))
      }
      var difficulty by remember { mutableStateOf(DuelDifficulty.NORMAL) }
      val duel=remember(difficulty){Duel(difficulty)}
      var duelState by remember(difficulty){mutableStateOf(duel.state)}
      var duelSpell by remember(difficulty){mutableStateOf<String?>(null)}
      videoFile?.let{file->
       val revision=playbackRevision
       androidx.compose.ui.window.Dialog(onDismissRequest={closePayoff()}){
        val context=androidx.compose.ui.platform.LocalContext.current
        val view=remember(file,revision){android.widget.VideoView(context).apply{
         setVideoPath(file);setOnPreparedListener{if(playbackRevision==revision){it.setVolume(0f,0f);start()}}
         setOnCompletionListener{if(playbackRevision==revision&&videoFile==file)advancePayoff()}
         setOnErrorListener{_,_,_->if(playbackRevision==revision){mediaStatus="Video playback failed";closePayoff()};true}
        }}
        DisposableEffect(view){onDispose{view.stopPlayback()}}
        Column{
         key(file,revision){androidx.compose.ui.viewinterop.AndroidView(factory={view},modifier=Modifier.fillMaxWidth().height(240.dp))}
         TextButton(onClick={closePayoff()}){Text("Close video")}
        }
       }
      }
      if(page=="Home") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
         Card(Modifier.fillMaxWidth().border(1.dp,Brush.linearGradient(listOf(ArcaneGold.copy(alpha=0.8f),Color(0xFF58406E),ArcaneGold.copy(alpha=0.25f))),RoundedCornerShape(24.dp)),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color(0xD91C1428))) {
          Column(Modifier.fillMaxWidth().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
           ArcaneSigil(Modifier.size(156.dp))
           Text("Magic awaits",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
           Text(if(wandReady)"Your wand is ready. Explore spells and begin casting." else "Connect your wand or explore offline.")
           Button(onClick={page=if(wandReady)"Spells" else "Devices"},modifier=Modifier.fillMaxWidth()){Text(if(wandReady)"Explore spells" else "Connect a device")}
          }
         }
        }
        items(listOf("Casting" to "Live wand motion and spell feedback","Spells" to "Explore spells and practice casting","Duel" to "Challenge a virtual opponent","Restore" to "Restore movement guides, spell effects and audiovisual resources","Challenge" to "Timed spell casting trials","Quick Draw" to "Reaction duel against a virtual rival","Achievements" to "Review personal casting records","Local Duel" to "Two-player quick draw","Lighting" to "Environmental spell effects","Settings" to "Playback and privacy preferences")) { (destination,description) ->
         OutlinedCard(onClick={page=destination},modifier=Modifier.fillMaxWidth()) {
          Column(Modifier.padding(20.dp)){Text(if(destination=="Restore")"Magic library" else destination,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary);Text(description)}
         }
        }
        item {
         OutlinedCard(onClick={page="Profile"},modifier=Modifier.fillMaxWidth()){
          Column(Modifier.padding(20.dp)){Text(wizard.name.ifBlank{"Wizard profile"},style=MaterialTheme.typography.titleLarge);Text("House: "+wizard.house.name);Text("Personalize your wand and magic")}
         }
         Text("Offline companion • Personal use",style=MaterialTheme.typography.bodySmall)
        }
       }
      } else if(page=="Casting") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         var castingTools by rememberSaveable{mutableStateOf(false)}
         Text("THE CASTING CHAMBER",style=MaterialTheme.typography.labelLarge,color=ArcaneGold)
         Text("Channel your magic",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
         val castingHint=when{
          !wandReady->"Connect your wand to begin"
          !primaryMotion->"Wand connected • motion unavailable"
          castingTouch->"Draw your spell, then release"
          calibrationQuality==CalibrationQuality.READY->"Hold all four pads to cast"
          else->"Hold your wand still, tilted away from vertical"
         }
         val aura by animateFloatAsState(if(castingTouch)1f else 0.25f,label="casting aura")
         OutlinedCard(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.outlinedCardColors(containerColor=Color(0xD91C1428))){
          Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
           Text(if(!wandReady)"WAND OFFLINE" else if(castingTouch)"CASTING" else "WAND CONNECTED",style=MaterialTheme.typography.labelLarge,color=if(wandReady)Color(0xFF9DD8BE) else MaterialTheme.colorScheme.secondary)
           Text(castingHint)
           Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            repeat(4){i->Box(Modifier.size(16.dp).border(1.dp,ArcaneGold,CircleShape).background(if(touchMask and (1 shl i)!=0)ArcaneGold else Color.Transparent,CircleShape))}
           }
           Box(Modifier.fillMaxWidth().border(1.dp,ArcaneGold.copy(alpha=aura),RoundedCornerShape(20.dp))){
         androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF100D19),RoundedCornerShape(20.dp))){
          val radius=size.minDimension*0.43f
          drawCircle(Brush.radialGradient(listOf(Color(0x553F286F),Color.Transparent),center=center,radius=radius),radius=radius)
          for(r in listOf(1f,0.83f,0.52f))drawCircle(ArcaneGold.copy(alpha=0.22f),radius=radius*r,style=Stroke(width=1.dp.toPx()))
          for(i in 0 until 32){
           val a=i*Math.PI/16
           fun tick(f:Float)=Offset(center.x+(kotlin.math.cos(a)*radius*f).toFloat(),center.y+(kotlin.math.sin(a)*radius*f).toFloat())
           drawLine(ArcaneGold.copy(alpha=0.35f),tick(0.94f),tick(1f),strokeWidth=1.dp.toPx())
          }
          val trace=liveTrace
          val scale=minOf(size.width,size.height)/180f
          fun point(p:ReferencePoint)=androidx.compose.ui.geometry.Offset(size.width/2+(p.x*scale).toFloat(),size.height/2+(p.y*scale).toFloat())
          trace.zipWithNext().forEach{(a,b)->drawLine(Color(0x44E9C77B),point(a),point(b),strokeWidth=9.dp.toPx());drawLine(Color(0xFFE9C77B),point(a),point(b),strokeWidth=2.dp.toPx())}
          trace.lastOrNull()?.let{drawCircle(Color(0x33E9C77B),18.dp.toPx(),point(it));drawCircle(Color(0x77E9C77B),9.dp.toPx(),point(it));drawCircle(Color(0xFFFDF1CF),4.dp.toPx(),point(it))}
         }
           }
           if(!castingTouch)castVisual?.let{CastOutcome(it)}
           Text("LAST SPELL",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.secondary)
           Text(lastSpell,style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif,color=ArcaneGold)
          }
         }
         if(!wandReady)Button(onClick={page="Devices"},modifier=Modifier.fillMaxWidth()){Text("Connect my wand")}
         TextButton(onClick={castingTools=!castingTools}){Text(if(castingTools)"Hide casting diagnostics" else "Casting diagnostics")}
         if(castingTools||traceArmed){
         Text(recognitionDetail)
         Text("Stationary samples: $calibrationSamples")
         recognitionReport?.let{report->
          Text("Motion decision: "+report.decision.name.replace('_',' '))
          Text("Recognition computation: "+String.format(java.util.Locale.US,"%.2f",report.elapsedNanos/1000000.0)+" ms • "+report.candidates.size+" references")
          report.candidates.take(3).forEach{candidate->Text(candidate.name+" • distance "+String.format(java.util.Locale.US,"%.3f",candidate.distance)+" • correction "+candidate.rotationDegrees+"°")}
          Text("Lower distance is better; these scores are not probabilities.")
         }
         Text("Live trail uses projected motion, not absolute wand position.")
         Text("Personal gesture diagnostics",style=MaterialTheme.typography.titleLarge)
         Text("Record one valid projected gesture with a self-selected label. Does not change recognition templates.")
         var labelMenu by remember{mutableStateOf(false)}
         Box{
          OutlinedButton(enabled=!traceArmed,onClick={labelMenu=true}){Text(traceLabel)}
          DropdownMenu(expanded=labelMenu,onDismissRequest={labelMenu=false}){
           SpellCatalog.entries.forEach{entry->DropdownMenuItem(text={Text(entry.name)},onClick={traceLabel=entry.name;labelMenu=false})}
          }
         }
         Button(enabled=wandReady&&primaryMotion&&touchMask==0&&!traceArmed&&traceCount<100,onClick={traceArmed=true;traceStatus="Armed: cast "+traceLabel}){Text("Record next gesture")}
         if(traceArmed)TextButton(onClick={traceArmed=false;traceStatus="Recording cancelled"}){Text("Cancel recording")}
         Text("$traceCount / 100 private recordings • $traceStatus")
         traceStore.files().forEachIndexed{i,file->
          TextButton(onClick={exportTrace=file;traceExporter.launch("recaster-trace-"+(i+1)+".csv")}){Text("Export recording "+(i+1))}
         }
         var confirmClear by remember{mutableStateOf(false)}
         TextButton(enabled=traceCount>0,onClick={confirmClear=true}){Text("Delete recordings")}
         if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text("Delete all personal recordings?")},confirmButton={TextButton(onClick={confirmClear=false;traceArmed=false;traceStatus=runCatching{traceStore.clear();"Recordings deleted"}.getOrElse{"Deletion incomplete"};traceCount=traceStore.files().size}){Text("Delete")}},dismissButton={TextButton(onClick={confirmClear=false}){Text("Cancel")}})
         }
         Button(onClick={page="Devices"}){Text("Connection and motion controls")}
        }
       }
      } else if(page=="Restore") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Your magic library",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
         Text("Your illustrated spellbook and synthesized spell sounds are built in. Optional preserved resources add movement guides, original effects and media.")
         Text("61 / 61 spell illustrations and descriptions included",color=ArcaneGold,style=MaterialTheme.typography.titleMedium)
         Text("To add preserved content, select a ZIP of resources you are authorized to use. Everything stays on this phone.")
         OutlinedButton(onClick={
          val intent=android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/Blues-Hailfire/OpenCaster/blob/main/docs/media.md"))
          runCatching{startActivity(intent)}.onFailure{archiveStatus="Could not open resource guide"}
         }){Text("Where to find your magic library")}
         Text("Already have a library ZIP? Select it below.",style=MaterialTheme.typography.bodyMedium)
         Button(enabled=!mediaBusy&&!referenceBusy,onClick={archivePicker.launch(arrayOf("application/zip","application/x-zip-compressed","application/octet-stream"))}){Text("Restore magic library")}
         Text(archiveStatus)
         Text("Imports incrementally; earlier entries remain if an archive fails.")
        }
        item{ Text("Individual files (optional)",style=MaterialTheme.typography.titleMedium) }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
           Text("1. Gesture references",style=MaterialTheme.typography.titleLarge)
           Text("${importedNames.size} of 61 spell references installed")
           Text("Preservation library: 52 documented shapes; nine spells lack a reference in that source.")
           Text("Media stored: ${mediaStore.usedBytes()/1048576} MiB • available: ${mediaStore.availableBytes()/1048576} MiB")
           LinearProgressIndicator(progress={importedNames.size/61f},modifier=Modifier.fillMaxWidth())
           Button(enabled=!referenceBusy&&!mediaBusy,onClick={bulkReferencePicker.launch(arrayOf("image/svg+xml","text/xml","application/xml","application/octet-stream"))}){Text("Select gesture SVG files")}
           Text(importStatus)
          }
         }
        }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
           Text("2. Wand and box effects",style=MaterialTheme.typography.titleLarge)
           Text(if(macroFingerprint==null)"No imported effect library" else "Library fingerprint: "+macroFingerprint!!.take(12))
           Button(enabled=!referenceBusy&&!mediaBusy,onClick={macroPicker.launch(arrayOf("application/json","text/plain","application/octet-stream"))}){Text("Select spellbook JSON")}
           Text(macroStatus)
          }
         }
        }
        item{
         OutlinedCard(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
           Text("3. Magical audio and video",style=MaterialTheme.typography.titleLarge)
           val audioCount=remember(mediaStatus,mediaBusy){SpellCatalog.entries.count{mediaStore.files(it.name,SpellMediaKind.AUDIO).isNotEmpty()}}
           val videoCount=remember(mediaStatus,mediaBusy){SpellCatalog.entries.count{mediaStore.files(it.name,SpellMediaKind.VIDEO).isNotEmpty()}}
           val guardians=remember(mediaStatus,mediaBusy){mediaStore.patronusNames().size}
           Text("Built-in synthesized sound available for every spell")
           Text("Spells with imported audio: $audioCount / 61")
           Text("Spells with payoff video: $videoCount / 61")
           Text("Patronus guardians: $guardians")
           Button(enabled=!mediaBusy&&!referenceBusy,onClick={bulkMediaPicker.launch(arrayOf("audio/*","video/*"))}){Text("Select media files")}
           Text(mediaStatus)
          }
         }
        }
        item{
         Text("4. Personalize and connect",style=MaterialTheme.typography.titleLarge)
         Text("Set your wizard profile, then connect your wand and box when available. Imported content does not establish hardware compatibility.")
         OutlinedButton(onClick={page="Profile"}){Text("Wizard profile")}
         OutlinedButton(onClick={page="Devices"}){Text("Connect your wand")}
         OutlinedButton(onClick={page="Home"}){Text("Return home")}
        }
       }
      } else if(page=="Profile") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("YOUR WIZARD",style=MaterialTheme.typography.labelLarge,color=ArcaneGold)
         Text("Magical identity",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
         val totals=remember(progressRevision){SpellCatalog.entries.map{training.stats(it.name,PracticeSource.PHYSICAL)}}
         val mastered=totals.count{it.mastered}
         val houseTint=Color(android.graphics.Color.parseColor("#"+wizard.house.color))
         Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(houseTint.copy(alpha=0.65f),ArcaneInk)),RoundedCornerShape(24.dp)).border(1.dp,ArcaneGold.copy(alpha=0.65f),RoundedCornerShape(24.dp)).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
          Text("MAGICAL IDENTITY",style=MaterialTheme.typography.labelSmall,color=ArcaneGold,letterSpacing=2.sp)
          HouseInsignia(wizard.house,Modifier.size(156.dp))
          Text(wizard.name.ifBlank{"Wizard"},style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif,color=ArcaneGold)
          Text(wizard.house.name.lowercase().replaceFirstChar{it.uppercase()},style=MaterialTheme.typography.titleMedium)
          Text("Patronus • "+wizard.patronus.ifBlank{"Random"})
          if(wizard.wandName.isNotBlank())Text(wizard.wandName)
          HorizontalDivider(color=ArcaneGold.copy(alpha=0.3f))
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
           Column(horizontalAlignment=Alignment.CenterHorizontally){Text(totals.sumOf{it.successes.toLong()}.toString(),style=MaterialTheme.typography.headlineSmall,color=ArcaneGold);Text("Successful casts",style=MaterialTheme.typography.labelSmall)}
           Column(horizontalAlignment=Alignment.CenterHorizontally){Text("$mastered / "+totals.size,style=MaterialTheme.typography.headlineSmall,color=ArcaneGold);Text("Mastered spells",style=MaterialTheme.typography.labelSmall)}
          }
          val practiced=totals.count{it.successes>0}
          Text("SPELLBOOK PROGRESSION",style=MaterialTheme.typography.labelSmall,color=ArcaneGold,letterSpacing=1.sp)
          Canvas(Modifier.fillMaxWidth().height(24.dp)){
           val count=totals.size.coerceAtLeast(1)
           val cell=size.width/count
           totals.forEachIndexed{index,stats->
            val fill=if(stats.mastered)ArcaneGold else if(stats.successes>0)Color(0xFFB9A1D0) else Color(0xFF51435D)
            drawRoundRect(fill,topLeft=Offset(index*cell,0f),size=androidx.compose.ui.geometry.Size((cell*0.72f).coerceAtLeast(0.5f),size.height),cornerRadius=androidx.compose.ui.geometry.CornerRadius(cell*0.25f))
           }
          }
          Text("$mastered mastered • ${practiced-mastered} in progress • ${totals.size-practiced} not started",style=MaterialTheme.typography.labelMedium)
          Text("Ten successful physical casts master a spell.",style=MaterialTheme.typography.bodySmall)
         }
         Button(onClick={page="Spells"},modifier=Modifier.fillMaxWidth()){Text("Explore my spellbook")}
         Text("Customize your identity",style=MaterialTheme.typography.titleLarge,fontFamily=FontFamily.Serif)
         OutlinedTextField(value=wizard.name,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(name=v)},label={Text("Wizard name")},singleLine=true)
         Text("Choose your House",style=MaterialTheme.typography.titleMedium)
        }
        items(WizardHouse.entries){house->
         OutlinedCard(onClick={wizard=wizard.copy(house=house);MagicEvent.entries.firstOrNull{it.name=="HOUSE_"+house.name}?.let{playEvent(it)}},modifier=Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=Color(android.graphics.Color.parseColor("#"+house.color)).copy(alpha=if(wizard.house==house)0.45f else 0.15f))){
          Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
           HouseInsignia(house,Modifier.size(52.dp))
           Text(if(house==WizardHouse.NONE)"No House selected" else house.name.lowercase().replaceFirstChar{it.uppercase()},Modifier.padding(start=12.dp).weight(1f),style=MaterialTheme.typography.titleMedium)
           if(wizard.house==house)Text("Selected",color=ArcaneGold,style=MaterialTheme.typography.labelMedium)
          }
         }
        }
        item{
         Text("Your Patronus",style=MaterialTheme.typography.titleLarge,fontFamily=FontFamily.Serif)
         OutlinedTextField(value=wizard.patronus,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(patronus=v)},label={Text("Patronus preference")},singleLine=true)
         Text(if(mediaStore.patronusNames().isEmpty())"Guardian videos are not yet available in your magic library." else "Choose your guardian or let magic decide.")
         Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=wizard.patronus.isBlank()||PatronusMedia.key(wizard.patronus)=="random",onClick={wizard=wizard.copy(patronus="Random")});Text("Random")}
         mediaStore.patronusNames().forEach{guardian->
          Row(verticalAlignment=Alignment.CenterVertically){
           RadioButton(selected=PatronusMedia.key(wizard.patronus)==PatronusMedia.key(guardian),onClick={wizard=wizard.copy(patronus=guardian)})
           Text(guardian.replaceFirstChar{it.uppercase()},Modifier.weight(1f))
           TextButton(onClick={closePayoff();showPayoff(mediaStore.patronusVideo(guardian)?.absolutePath)}){Text("Preview")}
          }
         }
         TextButton(onClick={page="Restore"}){Text("Manage magic library")}
         OutlinedTextField(value=wizard.wandName,onValueChange={v->if(v.length<=60&&v.none{it.isISOControl()})wizard=wizard.copy(wandName=v)},label={Text("Wand nickname")},singleLine=true)
         Button(modifier=Modifier.fillMaxWidth(),onClick={wizardStatus=if(wizardStore.save(wizard))"Profile saved" else "Save failed"}){Text("Save profile")}
         TextButton(onClick={if(wizardStore.reset()){wizard=WizardProfile();wizardStatus="Profile reset"}}){Text("Reset profile")}
         Text(wizardStatus)
        }
       }
      } else if(page=="Settings") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Settings",style=MaterialTheme.typography.headlineMedium)
         TextButton(onClick={onboarding=0}){Text("Replay welcome journey")}
         OutlinedButton(onClick={page="Restore"},modifier=Modifier.fillMaxWidth()){Text("Manage magic library")}
         Text("Default wand color")
         wandColors.forEach{(name,rgb)->
          Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=wandColor==rgb,onClick={settings.wandColor=rgb;changeWandColor(rgb)});Box(Modifier.size(24.dp).background(Color(0xFF000000.toInt() or rgb),CircleShape));Text(name,Modifier.padding(start=8.dp))}
         }
         WandPlayer.entries.forEach{player->
          val address=remember(colorRevision,player){playerWands.address(player)}
          if(address!=null){
           val selected=remember(colorRevision,address){settings.individualColor(address)}
           Text("Player "+(if(player==WandPlayer.ONE)"1" else "2")+" wand color")
           Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=selected==null,onClick={settings.setIndividualColor(address,null);changeWandColor(wandColor)});Text("Use default")}
           wandColors.forEach{(name,rgb)->
            Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=selected==rgb,onClick={settings.setIndividualColor(address,rgb);changeWandColor(wandColor)});Text(name)}
           }
          }
         }
         Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=autoVideo,onCheckedChange={autoVideo=it;settings.autoVideo=it});Text("Automatic payoff videos")}
         Text("Hardware effects and physical lighting require activation each session.")
         Text("Gateway credentials are encrypted using Android Keystore when explicitly saved.")
         Button(onClick={page="Lighting"}){Text("Manage lighting configuration")}
         OutlinedButton(enabled=!gatewayBusy,onClick={settings.reset();applyWandColor(settings.wandColor);transport.stopCastingGlow();secondTransport.stopCastingGlow();transport.interruptWelcome();secondTransport.interruptWelcome();autoVideo=false;hardwareEffects=false;boxEffects=false;lightingEnabled=false;clearLighting()}){Text("Reset preferences and gateway")}
         Text(savedLightingStatus)
         Text("Reset preserves wizard profile, spell progress and imported media.")
        }
       }
      } else if(page=="Lighting") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Environmental lighting",style=MaterialTheme.typography.headlineMedium)
         Text("Preview and optional Home Assistant HTTPS gateway.")
         Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=lightingEnabled,onCheckedChange={lightingEnabled=it;if(!it){lightingPreview=false;lightingStatus="Preview disabled"}});Text("Enable spell lighting preview")}
         Box(Modifier.fillMaxWidth().height(120.dp).background(if(lightingPreview)Color(0xFFE9C77B) else Color(0xFF191622),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Text(if(lightingPreview)"LIGHTS ON" else "LIGHTS OFF",color=if(lightingPreview)Color.Black else Color.White)}
         Text(lightingStatus)
         OutlinedTextField(value=gatewayEndpoint,onValueChange={gatewayEndpoint=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("HTTPS Home Assistant origin")},singleLine=true)
         OutlinedTextField(value=gatewayEntity,onValueChange={gatewayEntity=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("Light entity ID")},singleLine=true)
         OutlinedTextField(value=gatewayToken,onValueChange={gatewayToken=it;invalidateGateway()},enabled=!gatewayBusy,label={Text("Access token")},visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation(),singleLine=true)
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          OutlinedButton(enabled=!gatewayBusy,onClick={saveLighting()}){Text("Save encrypted")}
          OutlinedButton(enabled=!gatewayBusy,onClick={clearLighting()}){Text("Forget gateway")}
         }
         Text(savedLightingStatus)
         Button(enabled=!gatewayBusy,onClick={gatewayRequest()}){Text("Test gateway")}
         Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=gatewayEnabled,enabled=gatewayVerified&&!gatewayBusy,onCheckedChange={gatewayEnabled=it});Text("Enable physical lighting")}
         if(gatewayBusy)CircularProgressIndicator()
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          OutlinedButton(enabled=gatewayEnabled&&!gatewayBusy,onClick={gatewayRequest(LightingRule("Lumos",true))}){Text("Physical on")}
          OutlinedButton(enabled=gatewayEnabled&&!gatewayBusy,onClick={gatewayRequest(LightingRule("Nox",false))}){Text("Physical off")}
         }
         Text("Lumos → Lights on")
         Text("Nox → Lights off")
         Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
          Button(enabled=lightingEnabled,onClick={previewLighting("Lumos")}){Text("Test Lumos")}
          Button(enabled=lightingEnabled,onClick={previewLighting("Nox")}){Text("Test Nox")}
         }
        }
       }
      } else if(page=="Achievements") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{Text("Wizard achievements",style=MaterialTheme.typography.headlineMedium);Text("Completed challenges and Quick Draw rounds")}
        items(listOf(false,true)){physical->
         val s=remember(physical,statsRevision){activityStats.load(physical)}
         Card(Modifier.fillMaxWidth()){
          Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
           Text(if(physical)"Physical wand" else "Simulation",style=MaterialTheme.typography.titleLarge)
           Text("Challenges: ${s.challenges} • Correct: ${s.correct} / ${s.attempted}")
           Text("Best score: ${s.bestScore} • Best streak: ${s.bestStreak}")
           Text("Quick Draw: ${s.wins} wins • ${s.duels-s.wins} losses")
           Text("Best winning recognition: "+(s.bestMs?.let{"$it ms"}?:"Not recorded"))
          }
         }
        }
       }
      } else if(page=="Local Duel") {
       var now by remember{mutableStateOf(challengeNow())}
       LaunchedEffect(Unit){while(true){now=challengeNow();val before=localDuel;val after=before?.tick(now);if(before?.finished==false&&after?.finished==true)localRounds++;localDuel=after;delay(50)}}
       DisposableEffect(Unit){onDispose{localDuel=null;localPhysical=false;localOne=0;localTwo=0;localRounds=0}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Local Duel",style=MaterialTheme.typography.headlineMedium)
         Text("Player 1: $localOne • Player 2: $localTwo • Rounds: $localRounds/9")
         if(localMatchFinished)Text(if(localOne==localTwo)"Match drawn" else if(localOne>localTwo)"Player 1 wins match" else "Player 2 wins match")
         val round=localDuel
         if(round==null||round.finished){
          if(round!=null)Text(when(round.winner){WandPlayer.ONE->"Player 1 wins";WandPlayer.TWO->"Player 2 wins";null->"No winner"})
          Button(enabled=!localMatchFinished,onClick={localPhysical=false;localDuel=LocalDuel.start(listOf("Lumos","Nox"),challengeNow())}){Text("Simulated round")}
          Button(enabled=!localMatchFinished&&wandReady&&secondReady,onClick={cancelCalibrationPractice();localPhysical=true;localDuel=LocalDuel.start(if(primaryMotion&&secondMotion&&importedNames.isNotEmpty())importedNames.sorted() else listOf("Lumos"),challengeNow())}){Text("Two-wand round")}
          Text("Motion starts automatically on supported wands. Without motion on both wands, rounds use Lumos firmware recognition.")
          TextButton(onClick={localOne=0;localTwo=0;localRounds=0;localDuel=null;localPhysical=false}){Text("New match / rematch")}
         }else{
          Text(round.spell,style=MaterialTheme.typography.headlineLarge)
          Text(if(now<round.readyAt)"WAIT" else "CAST!",style=MaterialTheme.typography.displayMedium)
          Text("Incorrect casts may be retried. First correct cast wins.")
          if(now>=round.readyAt)Text("Seconds remaining: "+((round.deadline-now).coerceAtLeast(0)+999)/1000)
          if(!localPhysical){
           Button(enabled=WandPlayer.ONE !in round.eliminated,onClick={localCast(WandPlayer.ONE,round.spell)}){Text("Player 1 cast")}
           Button(enabled=WandPlayer.TWO !in round.eliminated,onClick={localCast(WandPlayer.TWO,round.spell)}){Text("Player 2 cast")}
          }
          TextButton(onClick={localDuel=round.copy(finished=true);localRounds++}){Text("Skip spell / void round")}
         }
        }
       }
      } else if(page=="Quick Draw") {
       var now by remember{mutableStateOf(challengeNow())}
       var difficulty by remember{mutableStateOf(4000L)}
       LaunchedEffect(quickDraw?.readyAt){while(true){now=challengeNow();updateQuick(quickDraw?.tick(now));delay(50)}}
       DisposableEffect(Unit){onDispose{quickDraw=null;quickPhysical=false}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Quick Draw",style=MaterialTheme.typography.headlineMedium)
         Text("Wait for CAST, then complete the requested spell before your rival.")
         val round=quickDraw
         if(round==null||round.result!=null){
          round?.result?.let{r->Text(r.outcome.name.replace('_',' '),style=MaterialTheme.typography.headlineLarge);r.reactionMs?.let{Text("Recognition time: $it ms")}}
          Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
           listOf("Easy" to 6000L,"Normal" to 4000L,"Hard" to 2500L).forEach{(label,ms)->FilterChip(selected=difficulty==ms,onClick={difficulty=ms},label={Text(label)})}
          }
          Button(onClick={quickPhysical=false;quickDraw=QuickDraw.start(SpellCatalog.entries.map{it.name},challengeNow(),difficulty)}){Text("Simulated duel")}
          Button(enabled=wandReady&&importedNames.isNotEmpty(),onClick={cancelCalibrationPractice();quickPhysical=true;quickDraw=QuickDraw.start(importedNames.sorted(),challengeNow(),difficulty)}){Text("Wand duel")}
         }else{
          Text(round.spell,style=MaterialTheme.typography.headlineLarge)
          Text(if(now<round.readyAt)"WAIT" else "CAST!",style=MaterialTheme.typography.displayMedium,color=if(now<round.readyAt)Color(0xFFD96577) else Color(0xFF72B8A4))
          if(now>=round.readyAt)LinearProgressIndicator(progress={(1f-(now-round.readyAt).toFloat()/round.opponentMs).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
          if(!quickPhysical)Button(onClick={quickCast(round.spell)}){Text("Cast spell")}
          TextButton(onClick={quickDraw=null;quickPhysical=false}){Text("Cancel duel")}
         }
        }
       }
      } else if(page=="Challenge") {
       var now by remember{mutableStateOf(challengeNow())}
       LaunchedEffect(challenge?.startedMs){while(true){now=challengeNow();recordChallenge(now);delay(200)}}
       DisposableEffect(Unit){onDispose{challenge=null;challengePhysical=false}}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("Casting challenge",style=MaterialTheme.typography.headlineMedium)
         Text("Ten targets • 60 seconds • session scores only")
         val current=challenge
         if(current==null||current.finished(now)){
          if(current!=null){Text("Result: ${current.correct} / ${current.targets.size}");Text("Attempted: ${current.index} • Best streak: ${current.bestStreak}")}
          Button(onClick={challengePhysical=false;challengeRecorded=false;challenge=CastingChallenge.start(SpellCatalog.entries.map{it.name},challengeNow())}){Text("Start simulated challenge")}
          Button(enabled=wandReady&&importedNames.isNotEmpty(),onClick={cancelCalibrationPractice();challengePhysical=true;challengeRecorded=false;challenge=CastingChallenge.start(importedNames.sorted(),challengeNow())}){Text("Start wand challenge")}
         }else{
          Text(if(challengePhysical)"Physical wand" else "Simulation")
          Text("Time remaining: "+((current.remaining(now)+999)/1000)+" s")
          LinearProgressIndicator(progress={current.remaining(now)/current.durationMs.toFloat()},modifier=Modifier.fillMaxWidth())
          Text("Target ${current.index+1}: ${current.target(now)}",style=MaterialTheme.typography.headlineSmall)
          Text("Correct: ${current.correct} • Streak: ${current.streak} • Best: ${current.bestStreak}")
          if(!challengePhysical)Button(onClick={submitChallenge(current.target(challengeNow()))}){Text("Simulate correct cast")}
          OutlinedButton(onClick={submitChallenge(null)}){Text("Skip / miss")}
          TextButton(onClick={challenge=null;challengePhysical=false}){Text("End challenge")}
         }
        }
       }
      } else if(page=="Duel") {
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{
         Text("THE DUELING CHAMBER",style=MaterialTheme.typography.labelLarge,color=ArcaneGold)
         Text("Practice duel",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
         Text("Simulated opponent • turn-based",color=MaterialTheme.colorScheme.secondary)
         Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
          DuelDifficulty.entries.forEach{d->FilterChip(selected=d==difficulty,onClick={difficulty=d},label={Text(d.name.lowercase().replaceFirstChar{it.uppercase()})})}
         }
         Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF35243F),ArcaneInk)),RoundedCornerShape(24.dp)).border(1.dp,ArcaneGold.copy(alpha=0.5f),RoundedCornerShape(24.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
           Text("YOU",color=ArcaneGold);Text("OPPONENT",color=Color(0xFFD96577))
          }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)){
           Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            Text(duelState.health.toString(),style=MaterialTheme.typography.headlineMedium,color=ArcaneGold)
            val animatedHealth by animateFloatAsState(duelState.health.coerceIn(0,100)/100f,label="health health")
            LinearProgressIndicator(progress={animatedHealth},modifier=Modifier.fillMaxWidth(),color=ArcaneGold)
           }
           Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            Text(duelState.opponent.toString(),style=MaterialTheme.typography.headlineMedium,color=Color(0xFFD96577))
            val animatedHealth by animateFloatAsState(duelState.opponent.coerceIn(0,100)/100f,label="opponent health")
            LinearProgressIndicator(progress={animatedHealth},modifier=Modifier.fillMaxWidth(),color=Color(0xFFD96577))
           }
          }
          DuelArena(duelState,duelSpell)
          Text("Turn ${duelState.turn} • ${duelState.outcome}",modifier=Modifier.align(Alignment.CenterHorizontally))
         }
         Text("Choose your spell",style=MaterialTheme.typography.titleLarge,fontFamily=FontFamily.Serif)
        }
        items(listOf("Incendio","Wingardium Leviosa","Protego")){name->
         OutlinedCard(onClick={duelSpell=name;duelState=duel.cast(name);if(duelState.opponent<=0)playEvent(MagicEvent.CELEBRATION)},enabled=duelState.outcome==DuelOutcome.ACTIVE,modifier=Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=Color(0xFF211B2D))){
          Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
           SpellCatalog.find(name)?.let{SpellEmblem(it.name,it.category,Modifier.size(64.dp))}
           Spacer(Modifier.width(12.dp))
           Column(Modifier.weight(1f)){
            Text(name,fontFamily=FontFamily.Serif,style=MaterialTheme.typography.titleLarge,color=ArcaneGold)
            Text(when(name){"Incendio"->"25 damage";"Wingardium Leviosa"->"15 damage";else->"Block incoming damage"},style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
           }
          }
         }
        }
        item{
         OutlinedButton(onClick={duelSpell=null;duelState=duel.cast(null);playEvent(MagicEvent.MISHAP)},enabled=duelState.outcome==DuelOutcome.ACTIVE,modifier=Modifier.fillMaxWidth()){Text("Miss cast")}
         Button(onClick={duel.reset();duelSpell=null;duelState=duel.state;playEvent(MagicEvent.DUEL_INTRO)},modifier=Modifier.fillMaxWidth()){Text("New duel")}
        }
       }
      } else if(page=="Spells") {
       var spellSearch by rememberSaveable{mutableStateOf("")}
       var selectedSpell by rememberSaveable{mutableStateOf("")}
       LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item {
         Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
       Text("THE SPELLBOOK",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
       Text("Discover your magic",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
       Text("Learn the incantations. Practice the movements. Master your spells.",color=MaterialTheme.colorScheme.secondary)
       OutlinedTextField(value=spellSearch,onValueChange={spellSearch=it},label={Text("Find a spell")},singleLine=true,modifier=Modifier.fillMaxWidth())
       if(importedNames.size<SpellCatalog.entries.size) TextButton(onClick={page="Restore"}){Text("Optional movement guides • ${importedNames.size} / 61")}
       Text(practiceStatus)
       practiceTarget?.let{Text("Physical target: "+it);Row{TextButton(onClick={finishPractice(null)}){Text("Record miss")};TextButton(onClick={cancelCalibrationPractice()}){Text("Cancel practice")}}}
       var advanced by rememberSaveable{mutableStateOf(false)}
       TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Hide practice tools" else "Practice tools")}
       if(advanced){
       if(activeCheckpointBlocked){
        Text("Active checkpoint blocked")
        TextButton(onClick={cancelCalibrationPractice(true)}){Text("Discard blocked checkpoint")}
       }
       if(interruptedCalibration){
        Text("Interrupted calibration: "+(guidedCalibration?.target?:""))
        TextButton(enabled=wandReady,onClick={resumeInterruptedCalibration()}){Text("Resume calibration")}
        TextButton(onClick={cancelCalibrationPractice(true)}){Text("Discard interrupted calibration")}
       }
       if(calibrationHistoryStatus.isNotEmpty()) Text(calibrationHistoryStatus)
       if(calibrationSavePending){
        Text("Completed calibration awaiting save")
        TextButton(onClick={retryCalibrationSave()}){Text("Retry calibration save")}
       }
       OutlinedButton(onClick={calibrationExporter.launch("recaster-calibration.json")}){Text("Export calibration evidence")}
       if(calibrationExportStatus.isNotEmpty()) Text(calibrationExportStatus)
       }
         }
        }
        val orderedSpells=SpellCatalog.entries.sortedWith(compareBy({macroStore.information(it.name)["required_level"]?.toIntOrNull()?.takeIf{level->level>0}?:it.referenceLevel},{it.name}))
        items(orderedSpells.filter{spellSearch.isBlank()||it.name.contains(spellSearch.trim(),true)||it.category.toString().contains(spellSearch.trim(),true)},key={it.name}) { entry ->
         val expanded=selectedSpell==entry.name
         var spellTools by rememberSaveable(entry.name){mutableStateOf(false)}
         val mastery=remember(progressRevision,entry.name){training.stats(entry.name,PracticeSource.PHYSICAL).successes.coerceIn(0,10)}
         val originalInfo=remember(entry.name,macroFingerprint){macroStore.information(entry.name)}
         val accent=when(entry.category){"Curse"->Color(0xFFFF816D);"Jinx"->Color(0xFFBDA0FF);"Hex"->Color(0xFFF0A4C8);"Spell"->Color(0xFF83D8FF);else->ArcaneGold}
         OutlinedCard(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),colors=CardDefaults.outlinedCardColors(containerColor=Color(0xFF191422)),border=androidx.compose.foundation.BorderStroke(1.dp,accent.copy(alpha=if(expanded)0.65f else 0.25f))) {
          Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
          Box(Modifier.fillMaxWidth().height(if(expanded)176.dp else 124.dp).background(Brush.radialGradient(listOf(accent.copy(alpha=0.16f),Color(0xFF100D19))),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){
           SpellEmblem(entry.name,entry.category,Modifier.size(if(expanded)152.dp else 108.dp))
           Text(entry.category.uppercase(),Modifier.align(Alignment.TopStart).padding(10.dp),color=accent,style=MaterialTheme.typography.labelSmall,letterSpacing=1.sp)
           if(mastery==10)Text("MASTERED",Modifier.align(Alignment.BottomEnd).padding(10.dp),color=ArcaneGold,style=MaterialTheme.typography.labelSmall)
          }
          Text(entry.name,style=MaterialTheme.typography.headlineSmall,fontFamily=FontFamily.Serif,color=ArcaneGold)
          val description=originalInfo["description"]?:SpellLore.getValue(entry.name)
          if(description!=null)Text(description,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=if(expanded)Int.MAX_VALUE else 3,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
          originalInfo["pronunciation"]?.takeIf{!expanded}?.let{Text(it,style=MaterialTheme.typography.labelMedium,color=accent)}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("SPELL MASTERY",color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.labelSmall,letterSpacing=1.sp);Text("$mastery / 10 casts",color=ArcaneGold,style=MaterialTheme.typography.labelMedium)}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
           repeat(10){index->Box(Modifier.weight(1f).height(5.dp).background(if(index<mastery)accent else Color(0xFF3A2B49),RoundedCornerShape(3.dp)))}
          }
          OutlinedButton(onClick={selectedSpell=if(expanded)"" else entry.name},modifier=Modifier.fillMaxWidth(),border=androidx.compose.foundation.BorderStroke(1.dp,accent.copy(alpha=0.5f))){Text(if(expanded)"Close spell" else "Explore spell",color=accent)}
          if(expanded) {
           Text("Category: ${originalInfo["spell_type"]?:entry.category} • Reference level: ${originalInfo["required_level"]?:entry.referenceLevel}")
           originalInfo["incantation_name"]?.let{Text(it)}
           originalInfo["pronunciation"]?.let{Text("Pronunciation: "+it)}
           originalInfo["difficulty"]?.let{Text("Difficulty: "+it)}
           originalInfo["notable_uses"]?.let{Text(it)}
           originalInfo["spell_active"]?.let{Text("Manifest availability: "+if(it=="true")"Active" else "Inactive")}
           originalInfo["compatible_devices"]?.takeIf{it!="[]"}?.let{Text("Documented devices: "+it)}
           if(entry.name.equals("Colovaria",true)){
            Text("Choose your house")
            WizardHouse.entries.forEach{house->
             Row(verticalAlignment=Alignment.CenterVertically){
              RadioButton(selected=wizard.house==house,onClick={
               val updated=wizard.copy(house=house)
               if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved";MagicEvent.entries.firstOrNull{it.name=="HOUSE_"+house.name}?.let{playEvent(it)}}else wizardStatus="Save failed"
              })
              Text(house.name.lowercase().replaceFirstChar{it.uppercase()})
             }
            }
            Text(wizardStatus)
           }
           if(entry.name.equals("Expecto Patronum",true)){
            Text("Choose your Patronus")
            Row(verticalAlignment=Alignment.CenterVertically){
             RadioButton(selected=wizard.patronus.isBlank()||PatronusMedia.key(wizard.patronus)=="random",onClick={val updated=wizard.copy(patronus="Random");if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved"}else wizardStatus="Save failed"})
             Text("Random")
            }
            mediaStore.patronusNames().forEach{guardian->
             Row(verticalAlignment=Alignment.CenterVertically){
              RadioButton(selected=PatronusMedia.key(wizard.patronus)==PatronusMedia.key(guardian),onClick={
               val updated=wizard.copy(patronus=guardian)
               if(wizardStore.save(updated)){wizard=updated;wizardStatus="Profile saved"}else wizardStatus="Save failed"
              })
              Text(guardian.replaceFirstChar{it.uppercase()},Modifier.weight(1f))
              TextButton(onClick={closePayoff();showPayoff(mediaStore.patronusVideo(guardian)?.absolutePath)}){Text("Preview")}
             }
            }
            if(mediaStore.patronusNames().isEmpty())Text("No guardian videos imported")
            Text(wizardStatus)
           }
           Text("Casting movement",style=MaterialTheme.typography.titleMedium,color=ArcaneGold)
           if(entry.name !in importedNames){Text("Movement guide not installed.");TextButton(onClick={page="Restore"}){Text("Open magic library")}}
           val trace=remember(entry.name,importedNames,importStatus){references.records().firstOrNull{it.name==entry.name}?.let{GestureNormalization.normalize(GestureReferenceParser.parse(it.name,it.path).points)}}
           if(trace!=null){
            var demoSpeed by remember(entry.name){mutableStateOf(1f)}
            var demoRun by remember(entry.name){mutableStateOf(0)}
            var demoPlaying by remember(entry.name){mutableStateOf(false)}
            val demoProgress=remember(entry.name){androidx.compose.animation.core.Animatable(0f)}
            LaunchedEffect(trace,demoRun,demoPlaying,demoSpeed){
             if(demoPlaying){
              demoProgress.snapTo(0f)
              demoProgress.animateTo(1f,androidx.compose.animation.core.tween(durationMillis=(2400/demoSpeed).toInt(),easing=androidx.compose.animation.core.LinearEasing))
              demoPlaying=false
             }
            }
            Canvas(Modifier.fillMaxWidth().height(240.dp).background(Color(0xFF100D19),RoundedCornerShape(16.dp))){
             val scale=minOf(size.width,size.height)*0.72f
             fun point(p:ReferencePoint)=Offset(size.width/2+p.x.toFloat()*scale,size.height/2+p.y.toFloat()*scale)
             val radius=size.minDimension*0.43f
             drawCircle(Brush.radialGradient(listOf(Color(0x333F286F),Color.Transparent),radius=radius),radius=radius)
             for(r in listOf(0.45f,0.72f,1f))drawCircle(ArcaneGold.copy(alpha=0.12f),radius=radius*r,style=Stroke(1.dp.toPx()))
             for(i in 0 until 24){
              val angle=i*Math.PI/12
              fun tick(r:Float)=center+Offset((kotlin.math.cos(angle)*r).toFloat(),(kotlin.math.sin(angle)*r).toFloat())
              drawLine(ArcaneGold.copy(alpha=0.24f),tick(radius*0.94f),tick(radius),strokeWidth=1.dp.toPx())
             }
             val points=trace.map{point(it)}
             val lengths=points.zipWithNext().map{(a,b)->(b-a).getDistance()}
             val total=lengths.sum()
             points.zipWithNext().forEach{(a,b)->
              drawLine(ArcaneGold.copy(alpha=0.12f),a,b,strokeWidth=10.dp.toPx(),cap=StrokeCap.Round)
              drawLine(ArcaneGold.copy(alpha=0.65f),a,b,strokeWidth=2.5.dp.toPx(),cap=StrokeCap.Round)
             }
             if(total>0f){
              // Direction markers are spaced by actual path length, not sample count.
              fun at(distance:Float):Pair<Offset,Offset>{
               var remaining=distance.coerceIn(0f,total)
               for(i in lengths.indices){
                val length=lengths[i]
                if(length>0f&&(remaining<=length||i==lengths.lastIndex)){
                 val delta=points[i+1]-points[i]
                 return (points[i]+delta*(remaining/length).coerceIn(0f,1f)) to (delta/length)
                }
                remaining-=length
               }
               return points.last() to Offset.Zero
              }
              for(fraction in listOf(0.25f,0.5f,0.75f)){
               val (tip,direction)=at(total*fraction)
               val back=tip-direction*7.dp.toPx()
               val side=Offset(-direction.y,direction.x)*4.dp.toPx()
               drawLine(ArcaneGold,back+side,tip,strokeWidth=1.5.dp.toPx(),cap=StrokeCap.Round)
               drawLine(ArcaneGold,back-side,tip,strokeWidth=1.5.dp.toPx(),cap=StrokeCap.Round)
              }
              if(demoPlaying){
               var remaining=demoProgress.value*total
               for(i in lengths.indices){
                val length=lengths[i]
                if(length<=0f)continue
                val end=points[i]+(points[i+1]-points[i])*(remaining/length).coerceIn(0f,1f)
                if(remaining>0f){
                 drawLine(ArcaneGold.copy(alpha=0.25f),points[i],end,strokeWidth=12.dp.toPx(),cap=StrokeCap.Round)
                 drawLine(Color(0xFFFFF0B0),points[i],end,strokeWidth=4.dp.toPx(),cap=StrokeCap.Round)
                }
                remaining-=length
                if(remaining<=0f)break
               }
               val (tip,_)=at(demoProgress.value*total)
               drawCircle(Brush.radialGradient(listOf(Color.White,ArcaneGold.copy(alpha=0.45f),Color.Transparent),center=tip,radius=18.dp.toPx()),radius=18.dp.toPx(),center=tip)
               drawCircle(Color.White,radius=4.dp.toPx(),center=tip)
              }
             }
             drawCircle(Color(0xFF72B8A4),radius=6.dp.toPx(),center=points.first())
             drawCircle(Color(0xFFD96577),radius=5.dp.toPx(),center=points.last(),style=Stroke(2.dp.toPx()))
             if(capturedTarget==entry.name)capturedTrace.zipWithNext().forEach{(a,b)->drawLine(Color(0xFF83CFFF),point(a),point(b),strokeWidth=2.dp.toPx())}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
             Text("● Start",color=Color(0xFF72B8A4),style=MaterialTheme.typography.labelMedium)
             Text("› Direction",color=ArcaneGold,style=MaterialTheme.typography.labelMedium)
             Text("○ Finish",color=Color(0xFFD96577),style=MaterialTheme.typography.labelMedium)
            }
            if(capturedTarget==entry.name)Text("Blue: your last captured movement",color=Color(0xFF83CFFF),style=MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
             listOf(0.5f,1f,1.5f).forEach{speed->
              FilterChip(selected=demoSpeed==speed,onClick={demoSpeed=speed},label={Text("${speed}x")})
             }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
             Button(onClick={demoRun++;demoPlaying=true}){Text(if(demoPlaying)"Replay" else "Demonstrate")}
             if(demoPlaying)TextButton(onClick={demoPlaying=false}){Text("Stop")}
            }
            if(capturedTarget==entry.name)Text(recognitionDetail)
           }
           TextButton(onClick={spellTools=!spellTools}){Text(if(spellTools)"Hide resource tools" else "Resource tools")}
           if(spellTools){
           OutlinedButton(enabled=!referenceBusy,onClick={importTarget=entry.name;referencePicker.launch(arrayOf("image/svg+xml","text/xml","application/xml","application/octet-stream"))}){Text("Import gesture SVG")}
           if(entry.name in importedNames)TextButton(enabled=!referenceBusy,onClick={if(references.remove(entry.name)){reloadReferences();importStatus="Removed "+entry.name}}){Text("Remove local reference")}
           }
           Text("Reconstructed lighting • hardware unverified")
           OutlinedButton(enabled=hardwareEffects&&(entry.effects.isNotEmpty()||(macroFingerprint!=null&&macroStore.effect(entry.name,DeviceKind.WAND)!=null)||(boxEffects&&macroFingerprint!=null&&macroStore.effect(entry.name,DeviceKind.BOX)!=null)),onClick={playHardware(entry.name);playCue(entry.name)}){Text("Play on wand")}
           var preview by remember { mutableStateOf(0) }
           var glowing by remember { mutableStateOf(false) }
           if(spellTools){
           OutlinedButton(enabled=!mediaBusy,onClick={mediaTarget=entry.name;mediaKind=SpellMediaKind.AUDIO;mediaPicker.launch(arrayOf("audio/*"))}){Text("Import spell audio")}
           OutlinedButton(enabled=!mediaBusy,onClick={mediaTarget=entry.name;mediaKind=SpellMediaKind.VIDEO;mediaPicker.launch(arrayOf("video/*"))}){Text("Import payoff video")}
           }
           TextButton(onClick={playCue(entry.name)}){Text("Play spell sound")}
           TextButton(onClick={closePayoff();showPayoff(mediaStore.files(entry.name,SpellMediaKind.VIDEO).firstOrNull()?.absolutePath);if(videoFile==null)mediaStatus="No local video"}){Text("Play local video")}
           if(spellTools)TextButton(enabled=!mediaBusy,onClick={mediaStore.clear(entry.name,SpellMediaKind.AUDIO);mediaStore.clear(entry.name,SpellMediaKind.VIDEO);mediaStatus="Local media removed"}){Text("Remove local media")}
           if(mediaStatus.isNotEmpty())Text(mediaStatus)
           val cue=SpellFeedback.cue(entry.name)
           val glow by animateFloatAsState(if(glowing) 1f else 0.15f,label="spell glow")
           LaunchedEffect(preview) {
            if(preview>0) { glowing=true; delay(cue.durationMs.toLong()); glowing=false }
           }
           Box(Modifier.size(44.dp).alpha(glow).background(Color(cue.color),CircleShape))
           OutlinedButton(enabled=entry.effects.isNotEmpty(),onClick={playCue(entry.name);preview++}) { Text("Preview sound and light") }
           var stats by remember { mutableStateOf(training.stats(entry.name,PracticeSource.SIMULATED)) }
           val physical=remember(progressRevision,entry.name){training.stats(entry.name,PracticeSource.PHYSICAL)}
           Text("Physical practice: ${physical.successes}/${physical.attempts} • mastery ${physical.successes.coerceAtMost(10)}/10")
           val calibration=remember(progressRevision,entry.name){PhysicalCalibrationSummary.read(training,entry.name)}
           val observedRate=calibration.observedSuccessRate
           Text(if(observedRate==null) "Physical success rate: no scored attempts" else "Physical success rate: ${kotlin.math.round(observedRate*100).toInt()}% • ${calibration.misses} misses")
           Text(when {
            entry.name !in importedNames -> "Recognition readiness: gesture reference missing"
            !calibration.hasMinimumSamples() -> "Recognition readiness: preliminary evidence • ${calibration.attempts}/10 scored physical attempts"
            else -> "Recognition readiness: practice sample target reached • not an accuracy guarantee"
           })
           Text(when {
            entry.name !in importedNames -> "Next step: import a gesture reference before scored wand practice."
            !calibration.hasMinimumSamples() -> "Next step: complete ${10-calibration.attempts} more scored wand attempts."
            calibration.misses > 0 -> "Next step: review missed casts and compare your trace with the reference before adjusting your technique."
            else -> "Next step: repeat practice at varied casting speeds to check consistency."
           })
           val history=remember(progressRevision,entry.name){calibrationHistory.read().filter{it.target==entry.name}}
           if(history.isNotEmpty()){
            Text("Completed calibration sessions: ${history.size}")
            val analytics=remember(history){CalibrationAnalytics(history.map{it.summary})}
            val weighted=analytics.total.observedSuccessRate
            val best=analytics.bestRate
            val delta=analytics.latestDelta
            Text("Historical scored attempts: ${analytics.total.attempts}")
            if(weighted!=null) Text("Historical success rate: ${kotlin.math.round(weighted*100).toInt()}%")
            if(best!=null) Text("Personal best session: ${kotlin.math.round(best*100).toInt()}%")
            if(delta!=null){
             val change=kotlin.math.round(delta*100).toInt()
             Text("Latest session change: ${if(change>0) "+" else ""}$change percentage points")
            }
            Text("Based on retained completed sessions; not a recognition accuracy guarantee.")
            val latest=history.last().summary
            Text("Latest saved session: ${latest.successes}/${latest.attempts} successful")
            if(history.size>=2){
             val previous=history[history.lastIndex-1].summary
             Text("Previous saved session: ${previous.successes}/${previous.attempts} successful")
            }
           }
           guidedCalibration?.takeIf{it.target==entry.name}?.let{session->
            if(session.state==CalibrationSessionState.COMPLETED) Text(calibrationHistoryStatus)
            val revision=progressRevision
            val summary=remember(session,revision){session.summary}
            Text("Guided calibration: ${summary.attempts}/${session.goal} • ${session.state.name.lowercase()}")
            Text("Successful: ${summary.successes} • Missed: ${summary.misses}")
            val rate=summary.observedSuccessRate
            Text(if(rate==null) "Session success rate: no scored attempts" else "Session success rate: ${kotlin.math.round(rate*100).toInt()}%")
            Text(session.recommendation)
            Text("Observed practice outcomes, not guaranteed recognition accuracy.")
            if(session.state==CalibrationSessionState.ACTIVE) TextButton(onClick={cancelCalibrationPractice()}){Text("Cancel calibration")}
           }
           OutlinedButton(enabled=!activeCheckpointBlocked&&!interruptedCalibration&&!calibrationSavePending&&wandReady&&entry.name in importedNames&&!localPhysical&&!quickPhysical&&!challengePhysical,onClick={startGuidedCalibration(entry.name)}){Text("Start guided calibration")}
           OutlinedButton(enabled=wandReady,onClick={cancelCalibrationPractice();capturedTrace=emptyList();capturedTarget=null;recognitionDetail="Awaiting cast";physicalPractice.arm(entry.name);practiceTarget=entry.name;practiceStatus="Cast the selected spell with your wand"}){Text("Practice with wand")}
           Text("Simulated practice: ${stats.successes}/${stats.attempts}")
           Text("Simulated mastery: ${stats.successes.coerceAtMost(10)}/10")
           LinearProgressIndicator(progress={physical.successes.coerceAtMost(10)/10f},modifier=Modifier.fillMaxWidth())
           Button(onClick={
            val simulator=VirtualWand({ event ->
             if(event is WandEvent.Spell) stats=training.record(entry.name,SpellMatch(event.name,1.0,true),PracticeSource.SIMULATED)
            },{}, {})
            simulator.connect(); simulator.cast(entry.name); simulator.disconnect()
           }) { Text("Simulate successful cast") }
           OutlinedButton(onClick={stats=training.record(entry.name,null,PracticeSource.SIMULATED);playEvent(MagicEvent.MISHAP)}) { Text("Simulate missed cast") }
          }
         } }
        }
       }
      } else {
      var showDiagnostics by rememberSaveable { mutableStateOf(false) }
      LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
       item {
      Text("YOUR MAGICAL DEVICES",style=MaterialTheme.typography.labelLarge,color=ArcaneGold)
      Text("Wands & presentation box",style=MaterialTheme.typography.headlineMedium,fontFamily=FontFamily.Serif)
      DeviceConnectionCard("Primary wand",if(wandReady)if(primaryMotion)"Motion stream enabled" else "Connected • motion unavailable" else status,wandReady,battery)
      DeviceConnectionCard("Presentation box",if(boxStatus=="Live notifications enabled")"Notifications enabled" else boxStatus,boxStatus=="Live notifications enabled",boxBattery,box=true)
      DeviceConnectionCard("Player 2 wand",if(secondReady)if(secondMotion)"Motion stream enabled" else "Connected • motion unavailable" else secondStatus,secondReady,secondBattery)
      if(discoveryStatus.isNotEmpty())Text(discoveryStatus,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.secondary)
      if(discoveryStatus=="Scanning for wand and box")LinearProgressIndicator(modifier=Modifier.fillMaxWidth(),color=ArcaneGold)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
       Button(onClick={ devices.clear(); if(transport.hasPermissions()) transport.startScan() else permissionRequest.launch(transport.requiredPermissions()) }) { Text("Find devices") }
       OutlinedButton(onClick={autoDiscoverPrimary=false;autoDiscoverBox=false;handler.removeCallbacks(discoveryTick);transport.stopScan()}) { Text("Stop scan") }
      }
      OutlinedButton(onClick={autoDiscoverPrimary=false;forgetConnection("primary");transport.disconnect();playerWands.remove(WandPlayer.ONE);applyWandColor(wandColor);wandStatus("Disconnected")},modifier=Modifier.fillMaxWidth()) { Text("Disconnect") }
      Row(verticalAlignment=Alignment.CenterVertically){
       Switch(checked=hardwareEffects,onCheckedChange={hardwareEffects=it;if(!it){transport.stopCastingGlow();secondTransport.stopCastingGlow();transport.interruptWelcome();secondTransport.interruptWelcome()}})
       Text("Enable experimental wand lighting")
      }
      Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=boxEffects,onCheckedChange={boxEffects=it});Text("Include experimental box lighting")}
      Text(effectStatus)
      OutlinedButton(onClick={effectStatus=if(transport.clearLights())"Clear lights queued" else "Wand unavailable"}){Text("Clear wand lights")}
      OutlinedButton(onClick={autoDiscoverBox=false;forgetConnection("box");boxTransport.disconnect();boxBattery=null;boxStatus="Box disconnected"},modifier=Modifier.fillMaxWidth()){Text("Disconnect box")}
      OutlinedButton(onClick={showDiagnostics=!showDiagnostics}){Text(if(showDiagnostics)"Hide diagnostics" else "Show diagnostics")}
      if(showDiagnostics){
      Text("Player 2 last spell: $secondSpell • Motion packets: $secondPackets")
      Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
       OutlinedButton(enabled=secondReady&&!secondMotion,onClick={if(secondTransport.startMotion()){resetSecond();secondMotion=true}}){Text("Start P2 motion")}
       OutlinedButton(onClick={if(secondTransport.stopMotion()){secondMotion=false;resetSecond()}}){Text("Stop P2 motion")}
      }
      }
      OutlinedButton(onClick={forgetConnection("secondary");secondReady=false;secondTransport.disconnect();secondMotion=false;resetSecond();playerWands.remove(WandPlayer.TWO);applyWandColor(wandColor);secondBattery=null;secondSpell="None";secondStatus="Disconnected"}){Text("Disconnect player 2")}
      if(showDiagnostics){
      Text("Motion diagnostics",style=MaterialTheme.typography.titleMedium)
      Text("Packets: $motionPackets • Samples: $motionSamples • Missing: $missingPackets")
      Text("Last recognized spell: $lastSpell")
      Text(recognitionDetail)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
       OutlinedButton(enabled=wandReady&&!primaryMotion,onClick={if(transport.startMotion()){resetMotion();primaryMotion=true;status="Motion start queued"}else status="Motion start unavailable"}){Text("Start motion")}
       OutlinedButton(onClick={if(transport.stopMotion()){resetMotion();primaryMotion=false;status="Motion stop queued"} else status="Motion stop unavailable"}){Text("Stop motion")}
      }
      }
      Text("Nearby Magic Caster devices",style=MaterialTheme.typography.titleMedium)
      if(devices.isEmpty()) Text("No matching devices discovered.")
       }
       items(devices,key={it.address}) { device ->
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
         Text(device.name,style=MaterialTheme.typography.titleMedium)
         Text("${device.kind} • ${device.rssi} dBm")
         Button(onClick={if(device.kind==DeviceKind.BOX){autoDiscoverBox=false;transport.stopScan();boxBattery=null;rememberConnection("box",device);boxTransport.connect(device)}else if(playerWands.assign(WandPlayer.ONE,device)){autoDiscoverPrimary=false;wandReady=false;battery=null;resetMotion();rememberConnection("primary",device);applyWandColor(wandColor);transport.connect(device)}else status="Wand assigned to player 2"}) { Text(if(device.kind==DeviceKind.WAND)"Connect player 1" else "Connect box") }
         if(device.kind==DeviceKind.WAND)OutlinedButton(onClick={if(playerWands.assign(WandPlayer.TWO,device)){transport.stopScan();secondReady=false;secondMotion=false;resetSecond();secondBattery=null;secondSpell="None";rememberConnection("secondary",device);applyWandColor(wandColor);secondTransport.connect(device)}else secondStatus="Wand assigned to player 1"}){Text("Connect player 2")}
        } }
       }
       item { Text("No firmware changes.",style=MaterialTheme.typography.bodySmall) }
      }
      }
      NavigationBar(modifier=Modifier.border(1.dp,Brush.horizontalGradient(listOf(Color(0xFF49371C),Color(0xFF68513A),Color(0xFF49371C))),RoundedCornerShape(22.dp)),containerColor=Color(0xF2110D1A),tonalElevation=0.dp,windowInsets=WindowInsets(0,0,0,0)) {
       listOf("Home","Devices","Spells","Duel").forEach { destination ->
        NavigationBarItem(selected=page==destination,onClick={page=destination},icon={ArcaneNavIcon(destination,page==destination)},label={Text(destination)},colors=NavigationBarItemDefaults.colors(selectedIconColor=ArcaneGold,selectedTextColor=ArcaneGold,indicatorColor=Color(0xFF3C294C),unselectedIconColor=Color(0xFFB4A6C5),unselectedTextColor=Color(0xFFB4A6C5)))
       }
      }
      }
     }
     }
    }
   }
  }
 }
 override fun onStart(){super.onStart();resumeDiscovery()}
 override fun onStop(){handler.removeCallbacks(discoveryTick);if(::transport.isInitialized)transport.stopScan();handler.removeCallbacks(castTimeout);handler.removeCallbacks(secondTimeout);resetMotion();resetSecond();gatewayEnabled=false;stopMovement();closePayoff();mediaPlayer?.release();mediaPlayer=null;audio?.release();audio=null;super.onStop()}
 override fun onDestroy() { handler.removeCallbacks(discoveryTick);handler.removeCallbacks(castTimeout); gatewayEnabled=false;gatewayToken="";gatewayWorker.shutdownNow();resetSecond();stopMovement();mediaWorker.shutdown(); mediaPlayer?.release();mediaPlayer=null; handler.removeCallbacks(flushCast); audio?.release(); audio=null; if(::transport.isInitialized) transport.close(); if(::boxTransport.isInitialized)boxTransport.close(); if(::secondTransport.isInitialized)secondTransport.close(); super.onDestroy() }
}
