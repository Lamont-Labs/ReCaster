package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.SpellCatalog
import com.lamontlabs.recaster.spell.SpellNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaintedSpellCatalogTest {
    @Test fun everyCatalogSpellHasLocalPaintedArt() {
        assertEquals(SpellCatalog.entries.map { SpellNames.key(it.name) }.toSet(), PaintedSpellCatalog.spellKeys)
    }

    @Test fun artUsesTheSpellCatalogCanonicalKeyWithoutClaimingEventArt() {
        assertNotNull(PaintedSpellCatalog.assetFor("   EXPECTO_PATRONUM "))
        assertNull(PaintedSpellCatalog.assetFor("HOUSE_GRYFFINDOR"))
        assertNull(PaintedSpellCatalog.assetFor(""))
    }
}
