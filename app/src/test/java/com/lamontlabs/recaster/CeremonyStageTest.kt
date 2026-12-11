package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.WandDesign
import org.junit.Assert.*
import org.junit.Test

class CeremonyStageTest {
    @Test fun fullSortingHatIncludesTipBrimAndBothTies() {
        assertTrue(sortingHatContour.any { (x,y) -> x > 300 && y < 12 })
        assertTrue(sortingHatContour.any { (x,y) -> x > 320 && y in 195..215 })
        assertTrue(sortingHatContour.any { (x,y) -> x < 65 && y > 320 })
        assertTrue(sortingHatContour.any { (x,y) -> x > 285 && y > 405 })
        assertTrue(sortingHatContour.all { (x,y) -> x in 0..403 && y in 0..425 })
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
