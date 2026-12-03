package com.lamontlabs.recaster.spell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementGuideCatalogTest {
    @Test
    fun everySpellHasExactlyOneBuiltInGuide() {
        assertEquals(SpellCatalog.entries.size, MovementGuideCatalog.all.size)
        assertEquals(61, MovementGuideCatalog.all.size)
        assertEquals(
            SpellCatalog.entries.map { it.name }.toSet(),
            MovementGuideCatalog.all.map { it.spellName }.toSet()
        )
        assertEquals(
            53,
            MovementGuideCatalog.all.count { it.origin == MovementGuideOrigin.LICENSED_DIAGRAM }
        )
        assertEquals(
            8,
            MovementGuideCatalog.all.count { it.origin == MovementGuideOrigin.RECASTER_SUGGESTION }
        )
    }

    @Test
    fun suggestionsAreValidAndSeparateFromMatchingReferences() {
        val suggestions = MovementGuideCatalog.all.filter {
            it.origin == MovementGuideOrigin.RECASTER_SUGGESTION
        }
        assertEquals(8, suggestions.size)
        suggestions.forEach { guide ->
            assertTrue(guide.points.size >= 2)
            assertTrue(guide.points.all {
                it.x.isFinite() && it.y.isFinite() && it.x in -1.0..1.0 && it.y in -1.0..1.0
            })
            assertFalse(guide.spellName in SpellCatalog.entries
                .filter { it.gestureReferenceAvailable }
                .map { it.name })
        }
    }
}
