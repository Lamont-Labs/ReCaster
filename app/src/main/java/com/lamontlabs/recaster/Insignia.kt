package com.lamontlabs.recaster

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/**
 * ReCaster's original 24-unit icon alphabet. Color is not a state cue on its
 * own: each role has a separate silhouette or is accompanied by a text label.
 * UI owns TalkBack labels and hit targets; these are strictly decorative.
 */
internal enum class Insignia(val outline: String, val accent: String = "", val strong: Boolean = false) {
    GRIMOIRE("M12 6C9 3.6 5.5 3 2.8 4.5V18C5.8 16.4 9.1 17 12 20c2.9-3 6.2-3.6 9.2-2V4.5C18.5 3 15 3.6 12 6ZM12 6v14 M5.8 9.2c1.1-.2 2.1 0 3 .4 M5.8 12.7c1.1-.2 2.1 0 3 .4",
        "M17 6.8l.7 2 2 .7-2 .7-.7 2-.7-2-2-.7 2-.7z"),
    DUEL("M3.4 19.8 18.9 4.3 M20.6 19.8 5.1 4.3 M5.6 20.9 2.6 17.9 M18.4 20.9 21.4 17.9",
        "M12 6.6l1 2.9 3 1-3 1-1 2.9-1-2.9-3-1 3-1z"),
    DEVICES("M9.4 6.7 6.9 4.3 2.7 8.5l4.2 4.2 2.5-2.5v7.6h9.2V14 M15.1 3.2l5.4 5.4-5.4 5.4-5.4-5.4z M14 17.8v2.9 M10.4 20.7h7.1",
        "M15.1 6.9l1.7 1.7-1.7 1.7-1.7-1.7z"),
    WIZARD("M12 2.7 21 5.8v5.3c0 4.4-3.5 7.8-9 10.3-5.5-2.5-9-5.9-9-10.3V5.8z M8 15.7c.9-2.7 7.1-2.7 8 0",
        "M12 6.7a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z"),
    WAND("M3.7 20.2 15.6 8.3 M4.5 15.6l3.9 3.9",
        "M17.4 1.9l1.2 3.7 3.7 1.2-3.7 1.3-1.2 3.7-1.3-3.7-3.7-1.3 3.7-1.2z"),
    WAND_OFF("M4.1 20 17.2 6.9 M3.9 4l16.2 16.1 M17.8 3v5 M15.3 5.5h5",
        ""),
    WAND_READY("M3 19.5 13.1 9.4 M15.1 13.9l2.4 2.4 4.1-4.4",
        "M16.1 1.5l1 3.4 3.4 1-3.4 1-1 3.4-1-3.4-3.4-1 3.4-1z"),
    WAND_WAIT("M4 20 14.5 9.5 M17 3.1v3.7 M19.4 5h-4.8 M18.7 12.5v5.8",
        "M18.7 20a1.05 1.05 0 1 0 0 2.1 1.05 1.05 0 0 0 0-2.1z"),
    WAND_GRIP("M3 19 13.6 8.4 M6.1 18.9l-2-2 M19 10.5l-3 4.1h2.6l-1.3 5.6 4.2-6.7h-2.7z",
        "M16.5 1.5l1 3.1 3.1 1-3.1 1-1 3.1-1-3.1-3.1-1 3.1-1z"),
    LIGHT("M8.2 15.7v-.4c0-2.2-2.7-3.3-2.7-6.9A6.5 6.5 0 0 1 18.5 8.4c0 3.6-2.7 4.7-2.7 6.9v.4z M9 19h6 M10.5 21.5h3",
        "M12 5l.9 2.5 2.6.9-2.6.9-.9 2.6-.9-2.6-2.6-.9 2.6-.9z"),
    SPEAKER("M7 3h10c1.2 0 2 .8 2 2v14c0 1.2-.8 2-2 2H7c-1.2 0-2-.8-2-2V5c0-1.2.8-2 2-2Z M12 11a3.1 3.1 0 1 0 0 6.2 3.1 3.1 0 0 0 0-6.2Z",
        "M12 5.5a1.45 1.45 0 1 0 0 2.9 1.45 1.45 0 0 0 0-2.9z"),
    TV("M4 4h16c1 0 1.8.8 1.8 1.8v9.3c0 1-.8 1.8-1.8 1.8H4c-1 0-1.8-.8-1.8-1.8V5.8C2.2 4.8 3 4 4 4z M12 17v3.4 M7.3 20.4h9.4",
        "M10.1 7l5 3.1-5 3.1z"),
    BOX("M3 7.6 7 4h10l4 3.6V19H3z M3 10h18 M7 7.6h10",
        "M9 9.9h6v4.3H9z"),
    APERTURE("M12 2.7a9.3 9.3 0 1 0 0 18.6 9.3 9.3 0 0 0 0-18.6Z",
        "M12 4.3Q13.5 10.5 19.7 12 13.5 13.5 12 19.7 10.5 13.5 4.3 12 10.5 10.5 12 4.3Z"),
    PATRONUS("M4 7.3C1.8 10.4 2.1 16 7 19.5 M20 16.7c2.2-3.1 1.9-8.7-3-12.2",
        "M12 2.7 14.3 9.8 21.4 12 14.3 14.3 12 21.3 9.7 14.3 2.6 12 9.7 9.8z"),
    HOUSE("M12 2.5 21 5.5v5.8c0 4.4-3.6 8-9 10.3-5.4-2.3-9-5.9-9-10.3V5.5Z",
        "M12 6.5l1.3 3.4 3.4 1.3-3.4 1.3-1.3 3.4-1.3-3.4-3.4-1.3 3.4-1.3z"),
    HERALDRY("M12 1.9 21.6 5v6c0 4.6-3.7 8.1-9.6 11-5.9-2.9-9.6-6.4-9.6-11V5z",
        "M12 2.3 21.1 5.4V11c0 4.3-3.5 7.7-9.1 10.6C6.4 18.7 2.9 15.3 2.9 11V5.4z"),
    LION("", "M5.3 7.7 8 6.8 9.1 4.1l4.3 1.5 2.5-1 2.7 4.2-1.4 1.3 1.7 2.4-1.3 1.5.3 2.4-2.4.1-1.4 3.1-2.4-2.2-2.8.9.5-3.4-2.9-.3 1.2-2.1-3.9-1.7z M9.8 8.3l2 1.3.9-2.1z", true),
    BADGER("", "M3.2 13.4 6.7 11 8.3 6.6 11.2 5l1.4 2 3.1-.2L20.8 10l-.9 4.3-5.3 3.3-5.6-.5-5.8-2.1z M6.3 13.9l3.9-1.1 3.1-4.9-2.4.7-2.1 3.1z M12.6 14.9l2.2-.7 3-4.4-2.1-.3z", true),
    EAGLE("", "M2.9 6.4 9 8.4 12 11l3-2.6 6.1-2-1.5 3.7-2 1.9-2.1.4-1 2.4 1 2.5-3.5 1.8-3.5-1.8 1-2.5-1-2.4-2.1-.4-2-1.9z", true),
    SERPENT("M16.8 7.7c-2.3-2.9-7-2.2-7.8.3-1.1 3.6 6.7 2.9 6 6.6-.5 2.7-4.6 3.9-7.5 2.2 M5.8 17.4l2.7-.2", "M15.9 4.6l5 .3-1.8 4.7-3.3-.9z", true),
    HOME("M2.8 11.3 12 3l9.2 8.3 M5.1 9.9v10.2h13.8V9.9 M10 20.1v-5.5h4v5.5"),
    SEARCH("M10 3.8a6.2 6.2 0 1 0 0 12.4 6.2 6.2 0 0 0 0-12.4z M14.5 14.5 20.7 20.7"),
    CLOSE("M5.6 5.6 18.4 18.4 M18.4 5.6 5.6 18.4"),
    BACK("M19.3 12H4.7 M11.1 5.7 4.7 12l6.4 6.3"),
    NEXT("M9 5.5 15.5 12 9 18.5"),
    ADD("M5.5 12h13 M12 5.5v13"),
    REMOVE("M5.5 12h13"),
    LOCK("M7.5 10V7.7a4.5 4.5 0 0 1 9 0V10 M6 10h12c.9 0 1.5.6 1.5 1.5v7c0 .9-.6 1.5-1.5 1.5H6c-.9 0-1.5-.6-1.5-1.5v-7c0-.9.6-1.5 1.5-1.5Z",
        "M12 12.7a1.6 1.6 0 1 0 0 3.2 1.6 1.6 0 0 0 0-3.2z M11.3 15h1.4v2h-1.4z"),
    MASTERY("M12 2.6 15 6l4.7.7-.8 4.7 1.1 4.1-4.6 1.4-3.4 3.8-3.4-3.8L4 15.5l1.1-4.1-.8-4.7L9 6Z M8.3 11.5l2.4 2.4 4.8-4.7"),
    TROPHY("M7 4h10v6.5c0 3.1-2 5.2-5 5.2s-5-2.1-5-5.2z M7 6H3v2c0 2 2 3.2 4 3.3 M17 6h4v2c0 2-2 3.2-4 3.3 M12 16v4 M8.1 20h7.8",
        "M12 6.2l.8 2.2 2.2.8-2.2.8L12 12l-.8-2-2.2-.8 2.2-.8z"),
    BRIDGE("M6 3.8h12c1.4 0 2.2.8 2.2 2.2v12c0 1.4-.8 2.2-2.2 2.2H6c-1.4 0-2.2-.8-2.2-2.2V6c0-1.4.8-2.2 2.2-2.2Z M12 7.4a4 4 0 1 0 0 8 4 4 0 0 0 0-8z",
        "M8 17.1h1.4v1.4H8zm3.3 0h1.4v1.4h-1.4zm3.3 0H16v1.4h-1.4z")
}

@Composable
internal fun ReCasterIcon(icon: Insignia, tint: Color, modifier: Modifier, accent: Color = tint) {
    val lines = remember(icon) { icon.outline.takeIf { it.isNotEmpty() }?.let { PathParser().parsePathString(it).toPath() } }
    val enamel = remember(icon) { icon.accent.takeIf { it.isNotEmpty() }?.let { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier) {
        val factor = size.minDimension / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            lines?.let { drawPath(it, tint, style = Stroke(if (icon.strong) 2.25f else 1.85f,
                cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            enamel?.let { drawPath(it, accent) }
        }
    }
}
