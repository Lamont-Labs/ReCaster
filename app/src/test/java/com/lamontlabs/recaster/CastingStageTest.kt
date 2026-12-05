package com.lamontlabs.recaster

import com.lamontlabs.recaster.spell.ReferencePoint
import org.junit.Assert.assertEquals
import org.junit.Test

class CastingStageTest {
    @Test fun shortTracesKeepTheSameScale() {
        assertEquals(90.0, castingTraceRange(emptyList()), 0.0)
        assertEquals(90.0, castingTraceRange(listOf(ReferencePoint(-12.0, 83.0))), 0.0)
    }

    @Test fun longTracesFitOnEitherAxisWithoutMovingTheOrigin() {
        assertEquals(170.0, castingTraceRange(listOf(ReferencePoint(-170.0, 0.0))), 0.0)
        assertEquals(142.0, castingTraceRange(listOf(ReferencePoint(102.0, -142.0))), 0.0)
    }
}
