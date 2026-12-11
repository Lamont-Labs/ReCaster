package com.lamontlabs.recaster.spell

/** Isolate luminous Patronus art from its near-black matte for the Wizard profile. */
internal fun profilePatronusPixel(argb: Int): Int {
    val originalAlpha = argb ushr 24
    val red = argb ushr 16 and 255
    val green = argb ushr 8 and 255
    val blue = argb and 255
    val peak = maxOf(red, green, blue)
    if (originalAlpha == 0 || peak <= 30) return 0

    // Portfolio artwork has a compressed navy floor. Feather it instead of
    // cutting out the dim fur or bright smoke with a hard color key.
    val t = ((peak - 30) / 30f).coerceAtMost(1f)
    val mask = t * t * (3f - 2f * t)
    val coverage = (2 * peak * 255 - peak * peak + 127) / 255
    val alpha = (originalAlpha * coverage * mask / 255f + .5f).toInt()
    if (alpha == 0) return 0

    // De-matte before Android premultiplies so the transparent fringe does not
    // carry the dark background onto the painted Wizard card.
    fun straight(channel: Int) = ((channel * 255 + coverage / 2) / coverage).coerceAtMost(255)
    return (alpha shl 24) or (straight(red) shl 16) or (straight(green) shl 8) or straight(blue)
}
