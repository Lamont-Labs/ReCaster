package com.lamontlabs.recaster.spell

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class WizardPatronusArtworkTest {
    @Test fun selectingDifferentPatronusesResolvesDifferentBundledPortraits() {
        val moth = WizardPatronusArtwork.select(" Moth ", listOf("moth"))
        val owl = WizardPatronusArtwork.select("owl", emptyList())
        assertEquals("patronus/moth.webp", (moth as WizardPatronusArtwork.Portrait).let { PatronusPortraits.path(it.form) })
        assertEquals("patronus/owl.webp", (owl as WizardPatronusArtwork.Portrait).let { PatronusPortraits.path(it.form) })
    }

    @Test fun everyCatalogChoiceHasItsOwnAvailableImage() {
        val paths = SpiritFormCatalog.all.map { form ->
            val artwork = WizardPatronusArtwork.select(form.name, emptyList()) as WizardPatronusArtwork.Portrait
            assertEquals(form.name, artwork.form.name)
            PatronusPortraits.path(artwork.form)
        }
        assertEquals(75, paths.toSet().size)
        paths.forEach { path -> assertTrue(path, File("src/main/assets", path).isFile) }
    }

    @Test fun importedPortraitOnlyUsesTheExactNamedGuardianAndNeverChoosesAtRandom() {
        val imports = listOf("red squirrel", "stag", "random")
        assertEquals(WizardPatronusArtwork.Imported("red squirrel"), WizardPatronusArtwork.select("Red-Squirrel", imports))
        listOf("", "Random", "unlisted").forEach {
            assertNull(WizardPatronusArtwork.select(it, imports))
        }
    }
}
