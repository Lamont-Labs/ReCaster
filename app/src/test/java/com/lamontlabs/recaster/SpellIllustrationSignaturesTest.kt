package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.SpellCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellIllustrationSignaturesTest {
    @Test
    fun everyCatalogSpellHasAStableUniqueSignature() {
        val names = SpellCatalog.entries.map { it.name }
        val signatures = names.map { SpellIllustrationSignatures.signature(it) }

        assertTrue(SpellIllustrationSignatures.validate(names).isEmpty())
        assertTrue(signatures.all { !it.isNullOrBlank() })
        assertEquals(names.size, signatures.toSet().size)
        assertEquals(signatures, names.map { SpellIllustrationSignatures.signature(it) })
    }

    @Test
    fun validationReportsMissingAndRepeatedSignatures() {
        val problems = SpellIllustrationSignatures.validate(
            names = listOf("Lumos", "Nox", "Unrenderable"),
            signatureFor = { name ->
                when (name) {
                    "Lumos", "Nox" -> "same-glyph"
                    else -> null
                }
            }
        )

        assertEquals(2, problems.size)
        assertTrue(problems.any { it.contains("Repeated illustration signature") })
        assertTrue(problems.any { it.contains("Missing illustration signature for 'Unrenderable'") })
    }

    @Test
    fun blankNamesHaveNoSignature() {
        assertFalse(SpellIllustrationSignatures.signature("   ").orEmpty().isNotBlank())
    }
}
