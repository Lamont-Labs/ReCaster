package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lamontlabs.recaster.spell.ReferencePoint

private val LessonGold = Color(0xFFE9C77B)
internal enum class CeremonyStage { SHOP, WAVE, WIGGLE, LUMOS }
internal enum class LessonResult {
    WAITING, DIFFERENT_SPELL, NO_MATCH, LUMOS;

    fun onCast(spell: String?): LessonResult = when {
        this == LUMOS -> this
        spell.equals("Lumos", ignoreCase = true) -> LUMOS
        spell == null -> NO_MATCH
        else -> DIFFERENT_SPELL
    }
}

@Composable
internal fun FirstCastLesson(
    modifier: Modifier, stage: CeremonyStage, wandReady: Boolean, boxReady: Boolean,
    liveMotion: Boolean, gripReady: Boolean, trace: List<ReferencePoint>,
    result: LessonResult, originSpell: String, onReturnToSpell: () -> Unit, onConnect: () -> Unit, onNext: () -> Unit,
    onBack: () -> Unit, onStudy: () -> Unit, onReplay: () -> Unit
) {
    val list = rememberLazyListState()
    val stages = CeremonyStage.entries.size
    LaunchedEffect(stage) { list.scrollToItem(0) }
    LazyColumn(modifier.fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            val scene=when(stage){
                CeremonyStage.SHOP -> PaintedScene.SHOP
                CeremonyStage.WAVE -> PaintedScene.SHOP_DETAIL
                CeremonyStage.WIGGLE -> PaintedScene.WAND
                CeremonyStage.LUMOS -> PaintedScene.SHOP_DETAIL
            }
            val cue=when(stage){
                CeremonyStage.SHOP -> "Welcome to the wand shop"
                CeremonyStage.WAVE -> "Give it a gentle wave"
                CeremonyStage.WIGGLE -> "Now hold it at the ready"
                CeremonyStage.LUMOS -> "Let there be light"
            }
            Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(10.dp))){
                PaintedBackdrop(scene,Modifier.matchParentSize(),cinematic=true)
                Text(cue,Modifier.align(Alignment.BottomCenter).padding(horizontal=15.dp,vertical=14.dp),
                    color=Ivory,fontFamily=FontFamily.Serif,style=MaterialTheme.typography.headlineMedium,
                    textAlign=TextAlign.Center)
            }
            Spacer(Modifier.height(8.dp))
            LessonProgress(stage.ordinal + 1, stages)
        }
        item {
            val folio = RoundedCornerShape(13.dp)
            Box(
                Modifier.fillMaxWidth().clip(folio)
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A2035), Color(0xFF181322))))
                    .border(1.dp, LessonGold.copy(alpha = .24f), folio)
            ) {
                RitualFolioCorners(Modifier.matchParentSize(), LessonGold, strength = .35f)
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (stage) {
                        CeremonyStage.SHOP -> {
                            Text("Meet your wand", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                            Text("If you have the presentation box, open its lid to wake it. Pick up your wand, then connect it when you're ready.")
                            SignalPill(if (wandReady) "Wand connected" else "Wand not connected", if (wandReady) SignalMood.READY else SignalMood.QUIET)
                            Text(if (boxReady) "Presentation box connected" else "Presentation box not connected (optional)")
                            OutlinedButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text("Open Devices") }
                        }
                        CeremonyStage.WAVE -> {
                            Text("Give it a wave", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                            Text("Make room around you. Hold the wand out and give it a gentle wave, then continue.")
                            Text("Self-guided warm-up · Continue when ready", style = MaterialTheme.typography.bodySmall)
                        }
                        CeremonyStage.WIGGLE -> {
                            Text("Try a little wiggle", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                            Text("Wiggle the wand gently, then hold it steady. In the next step, grip it between your thumb and index finger until ReCaster shows it is ready.")
                            Text("Self-guided warm-up · Continue when ready", style = MaterialTheme.typography.bodySmall)
                        }
                        CeremonyStage.LUMOS -> {
                            Text("Your first spell: Lumos", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                            Text("Hold the grip until it's ready, draw the guide's shape in the air, then lift your thumb and release the sensors.")
                            val feedback = when {
                                result == LessonResult.LUMOS -> "Lumos cast successfully"
                                !wandReady -> "Study the movement now; connect your wand to finish."
                                gripReady -> "Grip ready • Draw the spell"
                                result == LessonResult.DIFFERENT_SPELL -> "A different spell was detected. Try Lumos again."
                                result == LessonResult.NO_MATCH -> "No match. Hold steady, then try again."
                                else -> "Waiting for your grip"
                            }
                            val feedbackInk = when {
                                result == LessonResult.LUMOS -> Color(0xFFA6DFC2)
                                gripReady -> Color(0xFFA2D8FF)
                                else -> LessonGold
                            }
                            Text(
                                feedback,
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(feedbackInk.copy(alpha = .09f))
                                    .border(1.dp, feedbackInk.copy(alpha = .3f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                                color = feedbackInk, style = MaterialTheme.typography.titleSmall
                            )
                            if (!wandReady) OutlinedButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text("Connect wand") }
                            if (result == LessonResult.LUMOS) Button(onClick = onStudy, modifier = Modifier.fillMaxWidth()) {
                                Text("View Lumos in the Spellbook")
                            }
                            LiveLessonTrace(trace, liveMotion)
                            MovementGuidePanel("Lumos")
                            TextButton(onClick = onReplay) { Text("Replay ceremony") }
                        }
                    }
                    if (stage != CeremonyStage.LUMOS) AtlasPrimary(
                        if (stage == CeremonyStage.WIGGLE) "Learn Lumos" else "Continue",
                        onClick=onNext,modifier=Modifier.fillMaxWidth()
                    )
                    if (stage != CeremonyStage.SHOP || originSpell.isBlank()) {
                        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text(if (stage == CeremonyStage.SHOP) "Home" else "Previous")
                        }
                    }
                    if (originSpell.isNotBlank()) {
                        OutlinedButton(onClick = onReturnToSpell, modifier = Modifier.fillMaxWidth()) {
                            Text("Back to $originSpell")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonProgress(step: Int, count: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tooling = maxWidth >= 230.dp && LocalDensity.current.fontScale <= 1.55f
            if (tooling) RitualFolioRule(LessonGold, Modifier.size(42.dp, 7.dp).align(Alignment.CenterStart))
            Text(
                "Lesson $step of $count",
                modifier = Modifier.align(Alignment.Center).padding(horizontal = if (tooling) 46.dp else 4.dp),
                style = MaterialTheme.typography.labelLarge, color = LessonGold
            )
            if (tooling) RitualFolioRule(LessonGold, Modifier.size(42.dp, 7.dp).align(Alignment.CenterEnd))
        }
        LinearProgressIndicator(
            progress = { step / count.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), color = LessonGold,
            trackColor = LessonGold.copy(alpha = .13f), drawStopIndicator = {}
        )
    }
}

@Composable
internal fun LiveLessonTrace(trace: List<ReferencePoint>, liveMotion: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        when {
            !liveMotion -> "Live trace unavailable until the wand supplies motion."
            trace.isEmpty() -> "Your live wand movement will appear here."
            else -> "Your projected wand movement"
        },
        style = MaterialTheme.typography.bodySmall
    )
    if (liveMotion) Canvas(
        Modifier.fillMaxWidth().heightIn(min = 154.dp, max = 190.dp).height(165.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1E182C), Color(0xFF100D19))))
            .border(1.dp, LessonGold.copy(alpha = .2f), shape).semantics { contentDescription = "Live wand movement trace" }
    ) {
        val orbit = size.minDimension * .36f
        val line = .7.dp.toPx()
        val guide = LessonGold.copy(alpha = .22f)
        drawCircle(guide, orbit, style = Stroke(line))
        drawCircle(guide.copy(alpha = .12f), orbit + 5.dp.toPx(), style = Stroke(line))
        for (axis in listOf(Offset(1f, 0f), Offset(0f, 1f))) {
            for (direction in listOf(-1f, 1f)) {
                val vector = axis * direction
                drawLine(guide, center + vector * (orbit - 4.dp.toPx()),
                    center + vector * (orbit + 8.dp.toPx()), line)
            }
        }
        val scale = size.minDimension / 180f
        fun position(p: ReferencePoint) = Offset(center.x + p.x.toFloat() * scale, center.y + p.y.toFloat() * scale)
        trace.zipWithNext().forEach { (a, b) ->
            drawLine(LessonGold.copy(alpha = 0.30f), position(a), position(b), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
            drawLine(LessonGold, position(a), position(b), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        trace.lastOrNull()?.let { drawCircle(Color(0xFFFDF1CF), 4.dp.toPx(), position(it)) }
    }
}
