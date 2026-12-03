package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class SpiritFormCatalogTest {
    @Test fun originalGuideHasSeventyFiveUniqueForms() {
        assertEquals(75, SpiritFormCatalog.all.size)
        assertEquals(SpiritFormCatalog.all.size, SpiritFormCatalog.all.map { it.name.lowercase() }.toSet().size)
    }

    @Test fun selectedAnimalIsCaseInsensitive() {
        assertEquals(SpiritFormKind.AQUATIC, SpiritFormCatalog.find("dOlPhIn")?.kind)
        assertNull(SpiritFormCatalog.find("not an animal"))
    }
}
