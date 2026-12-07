package com.lamontlabs.recaster

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lamontlabs.recaster.spell.SpiritFormCatalog
import kotlinx.coroutines.delay
import java.util.Locale

internal enum class RoomPayoff(val spell: String, val title: String) {
    FIRE("Incendio", "The enchanted hearth"),
    STORM("Meteolojinx", "A storm on the horizon"),
    GUARDIAN("Expecto Patronum", "Your guardian appears");

    companion object {
        fun forSpell(name: String) = entries.firstOrNull { it.spell.equals(name, ignoreCase = true) }
    }
}

private val SceneGold = Color(0xFFE7C892)
private val SceneIvory = Color(0xFFF7EBD9)
private val SceneMuted = Color(0xFFC4B3C8)

@Composable
internal fun SpellSceneDialog(scene: RoomPayoff, patronus: String, onClose: () -> Unit) {
    val progress = remember(scene) { Animatable(0f) }
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(scene) {
        if (ValueAnimator.areAnimatorsEnabled()) progress.animateTo(1f, tween(3200, easing = FastOutSlowInEasing))
        else progress.snapTo(1f)
        delay(3000)
        close()
    }
    val reveal = remember(progress) { derivedStateOf { progress.value } }
    val form = remember(scene, patronus) {
        if (scene == RoomPayoff.GUARDIAN) SpiritFormCatalog.find(patronus) else null
    }
    val heightLimit = (LocalConfiguration.current.screenHeightDp * .84f).dp
    val dialogShape = RoundedCornerShape(19.dp)
    Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            shape = dialogShape,
            color = Color(0xFF170F20),
            contentColor = SceneIvory
        ) {
            Box {
                Column(
                    Modifier.heightIn(max = heightLimit).fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF271B32), Color(0xFF130D1B))))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            scene.spell.uppercase(Locale.ROOT),
                            modifier = Modifier.padding(top = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 2.sp, color = SceneGold, textAlign = TextAlign.Center
                        )
                        Text(
                            scene.title, modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = FontFamily.Serif, color = SceneIvory, textAlign = TextAlign.Center
                        )
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF10111A))
                        ) {
                            if (form != null) {
                                SpiritFormArtwork(form, Modifier.matchParentSize())
                            } else {
                                SpellIllustration(
                                    scene.spell, Modifier.matchParentSize().paintedCamera(reveal),
                                    animate = false, corner = 0.dp, highDefinition = true
                                )
                            }
                            SceneAtmosphere(scene, reveal, Modifier.matchParentSize())
                            SceneEngraving(Modifier.matchParentSize(), SceneGold, inset = 4.dp)
                        }
                        if (form != null) Text(
                            form.name, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif,
                            color = SceneIvory, textAlign = TextAlign.Center
                        )
                        Text(
                            "Original ReCaster scene", style = MaterialTheme.typography.labelSmall,
                            color = SceneMuted, textAlign = TextAlign.Center
                        )
                    }
                    HorizontalDivider(Modifier.padding(top = 9.dp), color = SceneGold.copy(alpha = .23f))
                    TextButton(
                        onClick = onClose, modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = SceneGold)
                    ) { Text("Dismiss effect", textAlign = TextAlign.Center) }
                }
                SceneEngraving(Modifier.matchParentSize(), SceneGold, inset = 5.dp)
            }
        }
    }
}

@Composable
private fun SceneAtmosphere(scene: RoomPayoff, reveal: State<Float>, modifier: Modifier) {
    Box(modifier) {
        // Grade the edges, leaving the painted focal point intact.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x360E0A16), .34f to Color.Transparent,
            .70f to Color.Transparent, 1f to Color(0x8A130D1B)
        )))
        when (scene) {
            RoomPayoff.FIRE -> SceneEmbers(Modifier.matchParentSize(), reveal, Color(0xFFFFBE79))
            RoomPayoff.GUARDIAN -> SceneEmbers(Modifier.matchParentSize(), reveal, Color(0xFFABDBF0))
            RoomPayoff.STORM -> Canvas(Modifier.matchParentSize()) {
                val phase = reveal.value
                // Widely spaced rain marks instead of a strobing lightning overlay.
                repeat(27) { i ->
                    val x = (((i * 47 + 13) % 101) / 101f) * size.width
                    val y = (((i * 39 + 3) % 109) / 109f + .48f * phase) % 1f * size.height
                    val length = size.height * (.045f + i % 3 * .012f)
                    drawLine(
                        Color(0xFFCADCF4).copy(alpha = .10f + i % 4 * .024f),
                        Offset(x, y), Offset(x - length * .25f, y + length), .55.dp.toPx()
                    )
                }
            }
        }
    }
}
