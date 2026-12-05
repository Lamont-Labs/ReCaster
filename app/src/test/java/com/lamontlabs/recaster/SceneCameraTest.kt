package com.lamontlabs.recaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneCameraTest {
    @Test fun settledOrReducedMotionSceneDoesNotShiftArtwork() {
        assertEquals(1f, entranceCamera(1f).scale, 0f)
        assertEquals(0f, entranceCamera(1f).verticalOffset, 0f)
    }

    @Test fun entranceEasingCannotExposeEdgesByOvershooting() {
        val start = entranceCamera(0f)
        val middle = entranceCamera(0.5f)
        val end = entranceCamera(1f)
        assertTrue(start.scale > middle.scale && middle.scale > end.scale)
        assertTrue(start.verticalOffset < middle.verticalOffset && middle.verticalOffset < 0f)
        assertEquals(start, entranceCamera(-0.3f))
        assertEquals(end, entranceCamera(1.3f))
    }
}
