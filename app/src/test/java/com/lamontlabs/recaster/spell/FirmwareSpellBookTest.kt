package com.lamontlabs.recaster.spell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareSpellBookTest {
    @Test
    fun firmwareEventsAreRememberedWithoutTemplates() {
        val book = FirmwareSpellBook()

        assertTrue(book.observe("lumos"))
        assertEquals(listOf("Lumos"), book.names())
        assertEquals(listOf("Lumos"), PhysicalSpellPool.available(book.names(), emptyList(), false))
    }

    @Test
    fun namesAreCanonicalizedAndInvalidValuesIgnored() {
        val book = FirmwareSpellBook(listOf("lumos", "Lumos", "custom_spell", "wingardium_leviosa"))

        assertEquals(listOf("Lumos", "Wingardium Leviosa", "custom spell"), book.names())
        assertFalse(book.observe("  "))
        assertFalse(book.observe("Lumos"))
        assertFalse(book.observe("invalid\u0000name"))
        assertFalse(book.observe("x".repeat(65)))
    }

    @Test
    fun localTemplatesOnlyJoinPoolWhenMotionIsAvailable() {
        val templates = listOf("Accio", "Protego")

        assertEquals(
            listOf("Lumos"),
            PhysicalSpellPool.available(listOf("Lumos"), templates, localMotionAvailable = false)
        )
        assertEquals(
            listOf("Accio", "Lumos", "Protego"),
            PhysicalSpellPool.available(listOf("Lumos"), templates, localMotionAvailable = true)
        )
    }

    @Test
    fun observedSpellListIsBounded() {
        val book = FirmwareSpellBook((0 until FirmwareSpellBook.MAX_OBSERVED_SPELLS).map { "custom $it" })

        assertEquals(FirmwareSpellBook.MAX_OBSERVED_SPELLS, book.names().size)
        assertFalse(book.observe("one more"))
    }
}
