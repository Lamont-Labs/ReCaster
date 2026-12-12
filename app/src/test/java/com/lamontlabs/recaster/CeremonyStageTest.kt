package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.WandDesign
import org.junit.Assert.*
import org.junit.Test

class CeremonyStageTest {
    @Test fun crestRailLeavesClearSpaceBeforeTheEmbeddedHatInPortrait() {
        for ((width, height) in listOf(360 to 640, 384 to 832, 360 to 900, 320 to 880, 432 to 768)) {
            val rail = sortingHallCrestRail(width, height)
            val paintedWidth = maxOf(width.toFloat(), (height + 36) * 899f/1749f)
            val paintedHatEdge = width - paintedWidth * (1f - 0.58f)
            assertTrue("The crest could cover the hat on ${width}×$height", 26 + rail + 7 <= paintedHatEdge)
            assertTrue("The crest has no usable space", rail >= 80)
        }
    }

    @Test fun eachWandUsesAnIndividualLongCaptionFreeCutout() {
        val contours = WandDesign.entries.map(::ceremonyWandContour)
        assertEquals(4, contours.size)
        assertEquals(4, contours.distinct().size)
        for (c in contours) {
            val width = c.maxOf { it.first } - c.minOf { it.first }
            val height = c.maxOf { it.second } - c.minOf { it.second }
            assertTrue(c.all { (x,y) -> x in 0..1080 && y in 170..300 })
            assertTrue(width > 760 && height in 24..75)
            assertTrue(c.size >= 17)
        }
    }
}
