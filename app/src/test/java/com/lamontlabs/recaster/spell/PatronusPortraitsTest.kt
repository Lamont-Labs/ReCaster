package com.lamontlabs.recaster.spell

import androidx.compose.ui.graphics.vector.PathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatronusPortraitsTest {
    @Test fun everyCatalogEntryHasItsOwnParseableSilhouette() {
        val forms = SpiritFormCatalog.all
        assertEquals(forms.map { it.name }.toSet(), PatronusPortraits.names)
        val drawings = forms.map { PatronusPortraits[it] }
        assertEquals(forms.size, drawings.map { it.silhouette }.toSet().size)
        drawings.forEach {
            assertTrue(PathParser().parsePathString(it.silhouette).toNodes().size > 8)
            assertTrue(PathParser().parsePathString(it.contours).toNodes().size > 3)
        }
    }
}
