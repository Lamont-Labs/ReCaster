package com.lamontlabs.recaster

import org.junit.Assert.assertEquals
import org.junit.Test

class FirstCastLessonTest {
    @Test fun onlyRecognizedLumosCompletesLesson() {
        val miss = LessonResult.WAITING.onCast(null)
        assertEquals(LessonResult.NO_MATCH, miss)
        val wrong = miss.onCast("Lumos Maxima")
        assertEquals(LessonResult.DIFFERENT_SPELL, wrong)
        val completed = wrong.onCast("lumos")
        assertEquals(LessonResult.LUMOS, completed)
        assertEquals(LessonResult.LUMOS, completed.onCast(null))
    }
}
