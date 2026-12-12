package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Run the same compiled checks against P08 and P09 MainActivity source. */
class MasteryReviewWiringTest {
    private val file = System.getenv("RECASTER_MASTER_TEST_APP")?.let(::File)
        ?: File("src/main/java/com/lamontlabs/recaster/MainActivity.kt")
    private val activity = file.readText()
    private val spells = activity.substringAfter("} else if(page==\"Spells\") {")
    private val profile = activity.substringAfter("} else if(page==\"Profile\") {")
        .substringBefore("Text(\"Choose your House\"")
    @Test fun levelEntryOpensMasteryInsteadOfSearch() {
        val masthead = file.resolveSibling("SpellbookDesign.kt").readText()
            .substringAfter("internal fun SpellbookMasthead(")
            .substringBefore("private fun SpellGestureMark")
        assertTrue(spells.contains("onProgress = { showProgress = !showProgress }"))
        assertTrue(spells.contains("onSearch = { showSearch = !showSearch;"))
        assertTrue(masthead.contains("IconButton(onClick = onProgress"))
        assertTrue(masthead.contains("· Mastery") && masthead.contains("Back to spells"))
    }
    @Test fun profileLinksToTheSameReadOnlyReview() {
        assertTrue(profile.contains("selectedSpell=\"\";showProgress=true;page=\"Spells\""))
        assertTrue(profile.contains("Review spell mastery"))
    }
    @Test fun reviewUsesOnlyReadOnlyDerivedPendingSpellsAndLinksToDetails() {
        val list=spells.substringAfter("item(key=\"mastery-heading\")").substringBefore("if (visibleSpells.isEmpty())")
        assertTrue(list.contains("progression.pendingMastery"))
        assertTrue(list.contains("items(pending") && list.contains("selectedSpell=task.name"))
        assertTrue(list.contains("task.masteryCasts") && list.contains("task.goal"))
        assertFalse(list.contains("transport.") || list.contains("training.") || list.contains("startActivity("))
    }
    @Test fun estimateAndCapAreExplicit() {
        assertTrue(spells.contains("xpToNextLevel"))
        assertTrue(spells.contains("next estimated level") && spells.contains("Local level cap reached"))
    }
    @Test fun reviewBackLeavesSpellbookAndSeparateScrollIsProtected() {
        assertTrue(activity.contains("enabled=page==\"Spells\" && activeSpell==null && showProgress"))
        assertTrue(spells.contains("state = if (showProgress) masteryListState else galleryState"))
    }
}
