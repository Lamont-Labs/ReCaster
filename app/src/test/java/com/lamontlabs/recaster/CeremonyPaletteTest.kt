package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.WizardHouse
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class CeremonyPaletteTest {
    private fun light(argb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 255).toDouble() / 255.0
            return if (c <= .04045) c / 12.92 else ((c + .055) / 1.055).pow(2.4)
        }
        return .2126 * channel(16) + .7152 * channel(8) + .0722 * channel(0)
    }
    @Test fun eachBrowsedHouseHasItsOwnReadableEnamelBeforeSelection() {
        val houses = WizardHouse.entries.filter { it != WizardHouse.NONE }
        val plates = houses.map { sortingPlate(it)!! }
        assertEquals(4, plates.map { it.top }.toSet().size)
        assertEquals(4, plates.map { it.trim }.toSet().size)
        for (plate in plates) {
            assertTrue((light(0xFFF9F0E9) + .05) / (light(plate.top) + .05) >= 4.5)
        }
        assertNull(sortingPlate(WizardHouse.NONE))
    }
    @Test fun cameraFramingMovesUpAndLeftWithoutExposingAnEdge() {
        val f = SortingHallFraming
        assertTrue(f.zoom > 1f)
        assertTrue(f.shiftX < 0f && f.shiftY < 0f)
        assertTrue(-f.shiftX < (f.zoom - 1f) * .5f)
        assertTrue(-f.shiftY < (f.zoom - 1f) * .5f)
    }
}
