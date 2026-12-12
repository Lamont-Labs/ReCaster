package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.WizardHouse

/** Saturated enamel stays dark enough to read ivory text; the metal and ornament distinguish the house. */
internal data class SortingPlate(val top: Long, val middle: Long, val depth: Long, val trim: Long, val shadow: Long)
internal fun sortingPlate(house: WizardHouse): SortingPlate? = when (house) {
    WizardHouse.GRYFFINDOR -> SortingPlate(0xFF793137, 0xFF4D1925, 0xFF271217, 0xFFF4CA82, 0xFF9F6043)
    WizardHouse.HUFFLEPUFF -> SortingPlate(0xFF6B4D1A, 0xFF483416, 0xFF251D11, 0xFFFFDB80, 0xFF85612A)
    WizardHouse.RAVENCLAW -> SortingPlate(0xFF2C507B, 0xFF182E55, 0xFF111C37, 0xFFE1B589, 0xFF805A47)
    WizardHouse.SLYTHERIN -> SortingPlate(0xFF265B47, 0xFF173B32, 0xFF102622, 0xFFDDE9DD, 0xFF7F9A8B)
    WizardHouse.NONE -> null
}
internal data class CeremonyFraming(val zoom: Float, val shiftX: Float, val shiftY: Float)
internal val SortingHallFraming = CeremonyFraming(1.085f, -.021f, -.027f)
