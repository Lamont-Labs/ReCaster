package com.lamontlabs.recaster.spell

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementGuideCatalogTest {
    @Test
    fun everySpellHasExactlyOneBuiltInGuide() {
        SpellCatalog.entries.forEach { spell ->
            assertNotNull("Missing movement guide for ${spell.name}", MovementGuideCatalog.forSpell(spell.name))
        }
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
    fun everyLicensedGuidePointsToABundledPng() {
        val pngSignature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        val licensedGuides = MovementGuideCatalog.all.filter {
            it.origin == MovementGuideOrigin.LICENSED_DIAGRAM
        }

        licensedGuides.forEach { guide ->
            assertNotNull("Missing image asset for ${guide.spellName}", guide.imageAsset)
            val asset = requireNotNull(guide.imageAsset)
            assertTrue("${guide.spellName} must reference a PNG", asset.endsWith(".png"))
            val file = File("src/main/assets/movement-guides/$asset")
            assertTrue("Missing bundled diagram for ${guide.spellName}: $asset", file.isFile)
            assertTrue("Diagram for ${guide.spellName} is not a valid PNG", file.length() >= pngSignature.size)
            assertTrue(
                "Diagram for ${guide.spellName} has an invalid PNG signature",
                file.inputStream().use { input -> input.readNBytes(pngSignature.size).contentEquals(pngSignature) }
            )
        }
    }

    @Test
    fun suggestionsAreValidAndSeparateFromMatchingReferences() {
        val suggestions = MovementGuideCatalog.all.filter {
            it.origin == MovementGuideOrigin.RECASTER_SUGGESTION
        }
        assertEquals(8, suggestions.size)
        suggestions.forEach { guide ->
            assertTrue(guide.instruction.startsWith("Suggested"))
            assertTrue(guide.imageAsset == null)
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
