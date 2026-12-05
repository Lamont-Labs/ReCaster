package com.lamontlabs.recaster

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.sin

internal enum class RoomPayoff(val spell: String, val title: String) {
    FIRE("Incendio", "The enchanted hearth"),
    STORM("Meteolojinx", "A storm on the horizon"),
    GUARDIAN("Expecto Patronum", "Your guardian appears");

    companion object {
        fun forSpell(name: String) = entries.firstOrNull { it.spell.equals(name, ignoreCase = true) }
    }
}

@Composable
internal fun SpellSceneDialog(scene: RoomPayoff, patronus: String, onClose: () -> Unit) {
    val progress = remember(scene) { Animatable(0f) }
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(scene) {
        if (android.animation.ValueAnimator.areAnimatorsEnabled()) progress.animateTo(1f, tween(3200))
        else progress.snapTo(1f)
        delay(3000)
        close()
    }
    Dialog(onDismissRequest = onClose) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1428))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(scene.spell.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color(0xFFE9C77B))
                Text(scene.title, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif)
                if (scene == RoomPayoff.GUARDIAN) {
                    val form = com.lamontlabs.recaster.spell.SpiritFormCatalog.find(patronus)
                    if (form != null) {
                        SpiritFormArtwork(form, Modifier.fillMaxWidth().height(200.dp))
                        Text(form.name)
                    } else SpellIllustration(scene.spell, Modifier.fillMaxWidth().height(200.dp))
                } else {
                    Canvas(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0C111E))) {
                        val fraction = progress.value
                        when (scene) {
                            RoomPayoff.FIRE -> {
                                drawCircle(Brush.radialGradient(listOf(Color(0xFF963913), Color.Transparent),
                                    Offset(center.x,size.height*.72f),size.width*.65f),size.width*.65f,
                                    Offset(center.x,size.height*.72f))
                                drawOval(Color(0xFF291A21),Offset(size.width*.15f,size.height*.76f),Size(size.width*.7f,size.height*.13f))
                                for (i in 0..8) {
                                    val x=size.width*(.23f+i*.068f);val bottom=size.height*.8f
                                    val movement=sin(fraction*13+i*.75f)
                                    val height=size.height*(.38f-i%3*.062f+movement*.055f)
                                    val path=Path().apply {
                                        moveTo(x-size.width*.043f,bottom)
                                        cubicTo(x-size.width*.10f,bottom-height*.43f,x+size.width*.06f*movement,bottom-height*.58f,x+size.width*.022f*movement,bottom-height)
                                        cubicTo(x+size.width*.021f,bottom-height*.48f,x+size.width*.119f,bottom-height*.3f,x+size.width*.06f,bottom)
                                        close()
                                    }
                                    drawPath(path,Brush.verticalGradient(listOf(Color(0xFFED582C),Color(0xFFFFBC52),Color(0xFFF5DC8C)),bottom-height,bottom))
                                }
                                for(i in 0..22){
                                    val x=size.width*(.18f+(i*17%71)/100f)
                                    val rise=(fraction*.55f+(i*11%67)/100f)%1f
                                    drawCircle(Color(0xFFFFC47D).copy(alpha=.65f*(1-rise)),size.minDimension*(.003f+i%3*.001f),
                                        Offset(x,size.height*(.76f-rise*.73f)))
                                }
                            }
                            RoomPayoff.STORM -> {
                                drawRect(Brush.verticalGradient(listOf(Color(0xFF253753),Color(0xFF0A1420))))
                                for(i in 0..5)drawOval(Color(0xFF131D32).copy(alpha=.75f),
                                    Offset(size.width*(i*.19f-.2f+fraction*.06f),size.height*(.12f+i%2*.07f)),
                                    Size(size.width*.45f,size.height*.30f))
                                for(i in 0..62){
                                    val x=size.width*(i*43%101)/100f
                                    val y=size.height*((i*37%103)/100f+fraction*1.6f)%size.height
                                    drawLine(Color(0xFF9DC2EE).copy(alpha=.32f),Offset(x,y),Offset(x-size.width*.035f,y+size.height*.10f),1.dp.toPx())
                                }
                                val bolt=Path().apply {
                                    moveTo(size.width*.63f,size.height*.12f);lineTo(size.width*.49f,size.height*.41f)
                                    lineTo(size.width*.60f,size.height*.41f);lineTo(size.width*.43f,size.height*.77f)
                                }
                                drawPath(bolt,Color(0xFF8AA9FF).copy(alpha=.20f+fraction*.34f),style=Stroke(5.dp.toPx()))
                                drawPath(bolt,Color(0xFFD5E3FF).copy(alpha=.32f+fraction*.44f),style=Stroke(1.2.dp.toPx()))
                            }
                            RoomPayoff.GUARDIAN -> Unit
                        }
                    }
                }
                Text("Original ReCaster scene", style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = onClose) { Text("Dismiss effect") }
            }
        }
    }
}
