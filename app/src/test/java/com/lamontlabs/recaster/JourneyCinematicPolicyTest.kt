package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class JourneyCinematicPolicyTest {
    @Test fun choicesHaveDistinctOptionalScenesWithoutReorderingOnboarding() {
        assertEquals(JourneyCinematic.SORTING_HAT, JourneyCinematicPolicy.forStage(1))
        assertEquals(JourneyCinematic.OLLIVANDERS, JourneyCinematicPolicy.forStage(2))
        assertNull(JourneyCinematicPolicy.forStage(0))
        assertNull(JourneyCinematicPolicy.forStage(3))
        assertNull(JourneyCinematicPolicy.forStage(-1))
        assertEquals(3, JourneyCinematic.entries.map { it.key }.toSet().size)
    }

    @Test fun seenAndReducedMotionSuppressOnlyTheRelevantScene() {
        for(scene in JourneyCinematic.entries) {
            assertTrue(JourneyCinematicPolicy.shouldPlay(scene, emptySet(), true))
            assertFalse(JourneyCinematicPolicy.shouldPlay(scene, setOf(scene.key), true))
            assertFalse(JourneyCinematicPolicy.shouldPlay(scene, emptySet(), false))
            val different=JourneyCinematic.entries.first { it!=scene }
            assertTrue(JourneyCinematicPolicy.shouldPlay(scene, setOf(different.key), true))
        }
        assertFalse(JourneyCinematicPolicy.shouldPlay(null,emptySet(),true))
    }
}
