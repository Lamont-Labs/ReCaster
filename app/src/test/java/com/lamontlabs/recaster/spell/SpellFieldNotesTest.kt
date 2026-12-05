package com.lamontlabs.recaster.spell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellFieldNotesTest {
    @Test fun everyStarterHasAFieldNoteAndPronunciation() {
        val starters = SpellCatalog.entries.filter { it.referenceLevel == 1 }
        assertEquals(8, starters.size)
        starters.forEach { spell ->
            val note = requireNotNull(SpellFieldNotes.find(spell.name)) { spell.name }
            assertEquals(1, note.referenceUnlockLevel)
            assertFalse(note.pronunciation.isNullOrBlank())
            assertFalse(note.overview.isBlank())
        }
    }

    @Test fun documentedOriginalScenesHaveDeviceNotesWithoutInventingCanonAppearances() {
        val scenes = listOf(
            "Lumos", "Lumos Maxima", "Nox", "Colovaria", "Scourgify", "Ventus",
            "Orchideous", "Locomotor", "Finite", "Incendio", "Meteolojinx", "Expecto Patronum"
        )
        scenes.forEach { spell ->
            val note = requireNotNull(SpellFieldNotes.find(spell)) { spell }
            assertFalse(note.originalDeviceUse.isNullOrBlank())
            assertTrue(note.sourceUrls.any { it.startsWith("https://checkout.harrypottermagiccasterwand.com/") })
        }
        assertNull(SpellFieldNotes.find("Meteolojinx")?.notableUse)
        assertNull(SpellFieldNotes.find("Ventus")?.notableUse)
    }

    @Test fun normalizationWorksAndUnknownSpellsDoNotGetInventedNotes() {
        assertEquals(SpellFieldNotes.find("Expecto Patronum"), SpellFieldNotes.find(" expecto_patronum "))
        assertNotNull(SpellFieldNotes.find("Arania Exumai"))
        assertNull(SpellFieldNotes.find("not_a_spell"))
    }

    @Test fun communityDuelTagsResolveToUniqueCatalogNames() {
        assertEquals(13, SpellFieldNotes.communityDuelTags.size)
        SpellFieldNotes.communityDuelTags.forEach { spell ->
            assertEquals(spell, SpellCatalog.find(spell)?.name)
            assertTrue(SpellFieldNotes.isCommunityDuelTagged(spell))
        }
        assertTrue(SpellFieldNotes.isCommunityDuelTagged("petrificus-totalus"))
        assertFalse(SpellFieldNotes.isCommunityDuelTagged("Lumos"))
    }

    @Test fun fieldNotesTrackCatalogAvailabilityWithoutPromisingPhysicalSupport() {
        val notes = SpellCatalog.entries.mapNotNull { spell ->
            SpellFieldNotes.find(spell.name)?.also { note ->
                assertEquals(spell.referenceLevel, note.referenceUnlockLevel)
                assertEquals(spell.gestureReferenceAvailable, note.communityGestureReferenceAvailable)
                assertTrue(note.sourceUrls.isNotEmpty())
                assertTrue(note.sourceUrls.all { it.startsWith("https://") })
            }
        }
        assertTrue(notes.size >= 30)
    }
}
