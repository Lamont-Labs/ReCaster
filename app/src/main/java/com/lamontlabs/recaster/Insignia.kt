package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/**
 * ReCaster's 24-unit utility controls. Color is not a state cue on its
 * own: each role has a separate silhouette or is accompanied by a text label.
 * UI owns TalkBack labels and hit targets; these are strictly decorative.
 */
internal enum class Insignia(val outline: String, val accent: String = "") {
    WAND_OFF("M4.1 20 17.2 6.9 M3.9 4l16.2 16.1 M17.8 3v5 M15.3 5.5h5",
        ""),
    WAND_READY("M3 19.5 13.1 9.4 M15.1 13.9l2.4 2.4 4.1-4.4",
        "M16.1 1.5l1 3.4 3.4 1-3.4 1-1 3.4-1-3.4-3.4-1 3.4-1z"),
    WAND_WAIT("M4 20 14.5 9.5 M17 3.1v3.7 M19.4 5h-4.8 M18.7 12.5v5.8",
        "M18.7 20a1.05 1.05 0 1 0 0 2.1 1.05 1.05 0 0 0 0-2.1z"),
    WAND_GRIP("M3 19 13.6 8.4 M6.1 18.9l-2-2 M19 10.5l-3 4.1h2.6l-1.3 5.6 4.2-6.7h-2.7z",
        "M16.5 1.5l1 3.1 3.1 1-3.1 1-1 3.1-1-3.1-3.1-1 3.1-1z"),
    APERTURE("M12 2.7a9.3 9.3 0 1 0 0 18.6 9.3 9.3 0 0 0 0-18.6Z",
        "M12 4.3Q13.5 10.5 19.7 12 13.5 13.5 12 19.7 10.5 13.5 4.3 12 10.5 10.5 12 4.3Z"),
    HOUSE("M12 2.5 21 5.5v5.8c0 4.4-3.6 8-9 10.3-5.4-2.3-9-5.9-9-10.3V5.5Z",
        "M12 6.5l1.3 3.4 3.4 1.3-3.4 1.3-1.3 3.4-1.3-3.4-3.4-1.3 3.4-1.3z"),
    HOME("M2.8 11.3 12 3l9.2 8.3 M5.1 9.9v10.2h13.8V9.9 M10 20.1v-5.5h4v5.5"),
    SEARCH("M10 3.8a6.2 6.2 0 1 0 0 12.4 6.2 6.2 0 0 0 0-12.4z M14.5 14.5 20.7 20.7"),
    CLOSE("M5.6 5.6 18.4 18.4 M18.4 5.6 5.6 18.4"),
    BACK("M19.3 12H4.7 M11.1 5.7 4.7 12l6.4 6.3"),
    NEXT("M9 5.5 15.5 12 9 18.5"),
    ADD("M5.5 12h13 M12 5.5v13"),
    REMOVE("M5.5 12h13"),
    LOCK("M7.5 10V7.7a4.5 4.5 0 0 1 9 0V10 M6 10h12c.9 0 1.5.6 1.5 1.5v7c0 .9-.6 1.5-1.5 1.5H6c-.9 0-1.5-.6-1.5-1.5v-7c0-.9.6-1.5 1.5-1.5Z",
        "M12 12.7a1.6 1.6 0 1 0 0 3.2 1.6 1.6 0 0 0 0-3.2z M11.3 15h1.4v2h-1.4z"),
    MASTERY("M12 2.6 15 6l4.7.7-.8 4.7 1.1 4.1-4.6 1.4-3.4 3.8-3.4-3.8L4 15.5l1.1-4.1-.8-4.7L9 6Z M8.3 11.5l2.4 2.4 4.8-4.7")
}

@Composable
internal fun ReCasterIcon(icon: Insignia, tint: Color, modifier: Modifier, accent: Color = tint) {
    val lines = remember(icon) { icon.outline.takeIf { it.isNotEmpty() }?.let { PathParser().parsePathString(it).toPath() } }
    val enamel = remember(icon) { icon.accent.takeIf { it.isNotEmpty() }?.let { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier) {
        val factor = size.minDimension / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            val metal = Brush.verticalGradient(
                0f to lerp(tint, Color.White, .30f), .44f to tint,
                1f to lerp(tint, Color(0xFFAE8E69), .30f), startY = 0f, endY = 24f)
            lines?.let { drawPath(it, metal, style = Stroke(2.1f,
                cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            enamel?.let { drawPath(it, accent) }
        }
    }
}
