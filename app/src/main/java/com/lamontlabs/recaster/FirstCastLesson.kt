package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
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
    result: LessonResult, onConnect: () -> Unit, onNext: () -> Unit,
    onBack: () -> Unit, onStudy: () -> Unit, onReplay: () -> Unit
) {
    val list = rememberLazyListState()
    LaunchedEffect(stage) { list.scrollToItem(0) }
    LazyColumn(modifier.fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PaintedTitle(PaintedScene.SHOP, "THE WAND CEREMONY", "Ollivanders", height = 200.dp)
            LinearProgressIndicator(
                progress = { (stage.ordinal + 1) / 4f },
                modifier = Modifier.fillMaxWidth(),
                color = LessonGold
            )
            SignalPill("Lesson ${stage.ordinal + 1} of 4", SignalMood.ACTION)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (stage) {
                    CeremonyStage.SHOP -> {
                        Text("Meet your wand", style = MaterialTheme.typography.headlineSmall)
                        Text("If you have the presentation box, open its lid to wake it. Pick up your wand, then connect it when you're ready.")
                        SignalPill(if (wandReady) "Wand connected" else "Wand not connected", if (wandReady) SignalMood.READY else SignalMood.QUIET)
                        Text(if (boxReady) "Presentation box connected" else "Presentation box not connected (optional)")
                        OutlinedButton(onClick = onConnect) { Text("Open Devices") }
                    }
                    CeremonyStage.WAVE -> {
                        Text("Give it a wave", style = MaterialTheme.typography.headlineSmall)
                        Text("Make room around you. Hold the wand out and give it a gentle wave, then continue.")
                        Text("This warm-up is self-guided.")
                    }
                    CeremonyStage.WIGGLE -> {
                        Text("Try a little wiggle", style = MaterialTheme.typography.headlineSmall)
                        Text("Wiggle the wand gently, then hold it steady. In the next step, grip it between your thumb and index finger until ReCaster shows it is ready.")
                        Text("This warm-up is self-guided.")
                    }
                    CeremonyStage.LUMOS -> {
                        Text("Your first spell: Lumos", style = MaterialTheme.typography.headlineSmall)
                        Text("Hold the grip until it's ready, draw the guide's shape in the air, then lift your thumb and release the sensors.")
                        val feedback = when {
                            result == LessonResult.LUMOS -> "Lumos cast successfully"
                            !wandReady -> "Study the movement now; connect your wand to finish."
                            gripReady -> "Grip ready • Draw the spell"
                            result == LessonResult.DIFFERENT_SPELL -> "A different spell was detected. Try Lumos again."
                            result == LessonResult.NO_MATCH -> "No match. Hold steady, then try again."
                            else -> "Waiting for your grip"
                        }
                        Text(feedback, color = if (gripReady) Color(0xFFA2D8FF) else LessonGold)
                        if (!wandReady) OutlinedButton(onClick = onConnect) { Text("Connect wand") }
                        if (result == LessonResult.LUMOS) Button(onClick = onStudy) { Text("View Lumos in the Spellbook") }
                        LiveLessonTrace(trace, liveMotion)
                        MovementGuidePanel("Lumos")
                        TextButton(onClick = onReplay) { Text("Replay ceremony") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text(if (stage == CeremonyStage.SHOP) "Home" else "Previous") }
                    if (stage != CeremonyStage.LUMOS) Button(onClick = onNext) {
                        Text(if (stage == CeremonyStage.WIGGLE) "Learn Lumos" else "Continue")
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveLessonTrace(trace: List<ReferencePoint>, liveMotion: Boolean) {
    val shape = RoundedCornerShape(18.dp)
    Text(
        when {
            !liveMotion -> "Live trace unavailable until the wand supplies motion."
            trace.isEmpty() -> "Your live wand movement will appear here."
            else -> "Your projected wand movement"
        },
        style = MaterialTheme.typography.bodySmall
    )
    if (liveMotion) Canvas(
        Modifier.fillMaxWidth().height(165.dp).background(Color(0xFF130F1E), shape)
            .semantics { contentDescription = "Live wand movement trace" }
    ) {
        drawCircle(LessonGold.copy(alpha = 0.22f), size.minDimension * 0.36f, style = Stroke(1.dp.toPx()))
        val scale = size.minDimension / 180f
        fun position(p: ReferencePoint) = Offset(center.x + p.x.toFloat() * scale, center.y + p.y.toFloat() * scale)
        trace.zipWithNext().forEach { (a, b) ->
            drawLine(LessonGold.copy(alpha = 0.30f), position(a), position(b), strokeWidth = 7.dp.toPx())
            drawLine(LessonGold, position(a), position(b), strokeWidth = 2.dp.toPx())
        }
        trace.lastOrNull()?.let { drawCircle(Color(0xFFFDF1CF), 4.dp.toPx(), position(it)) }
    }
}
