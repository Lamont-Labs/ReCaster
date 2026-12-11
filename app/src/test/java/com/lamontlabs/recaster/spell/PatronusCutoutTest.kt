package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class PatronusCutoutTest {
    @Test fun blackAndNearBlackBlueDisappear() {
        for (argb in listOf(0xFF000000.toInt(), 0xFF050913.toInt(), 0xFF010B10.toInt())) {
            assertEquals(0, profilePatronusPixel(argb) ushr 24)
        }
    }

    @Test fun spectralEdgesAreTranslucentWithoutDimmingTheirColor() {
        val input = 0xFF335C88.toInt()
        val out = profilePatronusPixel(input)
        val alpha = out ushr 24
        assertTrue(alpha in 80..231)
        for (shift in listOf(0, 8, 16)) {
            val original = input shr shift and 255
            val overBlack = (out shr shift and 255) * alpha / 255.0
            assertTrue(abs(overBlack - original) <= 2.0)
        }
        assertEquals(0xFFF3F8FF.toInt(), profilePatronusPixel(0xFFF3F8FF.toInt()))
    }

    @Test fun sourceAlphaIsNeverIncreasedAndTheSoftEdgeDoesNotStep() {
        val input = 0x704070C0
        assertTrue((profilePatronusPixel(input) ushr 24) in 1..0x70)
        assertEquals(0,profilePatronusPixel(0x00FFFFFF) ushr 24)
        val levels=(19..46).map { profilePatronusPixel(0xFF000000.toInt() or it) ushr 24 }
        assertTrue(levels.zipWithNext().all { (a,b) -> b-a in 0..7 })
        assertTrue(levels.last()>levels.first())
    }
}
