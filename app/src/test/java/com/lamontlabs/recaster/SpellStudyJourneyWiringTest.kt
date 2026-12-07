package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellStudyJourneyWiringTest {
    private val source = sequenceOf(
        File("src/main/java/com/lamontlabs/recaster/MainActivity.kt"),
        File("app/src/main/java/com/lamontlabs/recaster/MainActivity.kt")
    ).first { it.isFile }.readText()

    @Test fun movementJumpStillTargetsTheThirdChapter() {
        assertEquals(2, SpellStudyChapter.MOVEMENT.ordinal)
        val sequence = listOf("spell-hero", "spell-mastery", "spell-guide", "spell-casting-help")
            .map { source.indexOf("item(key = \"$it\")") }
        assertTrue(sequence.all { it >= 0 })
        assertEquals(sequence.sorted(), sequence)
    }

    @Test fun deviceReturnRestoresTheSameSpellsMovement() {
        val restore = source.substringAfter("fun returnToSpellMovement()")
            .substringBefore("val activeSpell")
        assertTrue(restore.contains("val origin = spellToResumeFromDevices"))
        assertTrue(restore.contains("selectedSpell = origin"))
        assertTrue(restore.contains("resumeAtMovement = true"))
        assertTrue(source.contains("detailList.scrollToItem(movementIndex)"))
        assertTrue(source.contains("spellToResumeFromDevices = entry.name"))
    }

    @Test fun movementPanelReusesThePhysicalPracticeEntryPoint() {
        val movement = source.substringAfter("item(key = \"spell-guide\")")
            .substringBefore("item(key = \"spell-casting-help\")")
        assertTrue(movement.contains("MovementGuidePanel(entry.name)"))
        assertTrue(movement.contains("SpellStudyCasting("))
        assertTrue(movement.contains("physicalPractice.arm(entry.name)"))
        assertTrue(movement.contains("practiceTarget = entry.name"))
        assertTrue(movement.contains("LiveLessonTrace(liveTrace, primaryMotion)"))
    }
}
