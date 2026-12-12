package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class GiftWrappingLayoutTest {
    @Test fun tagStaysUpperLeftAndUnwrapTargetOnRibbon() {
        for ((width,height) in listOf(320 to 480,360 to 740,393 to 852,852 to 393)) {
            val layout = giftWrapLayout(width.toFloat(),height.toFloat())
            assertTrue(layout.tagLeft in 12f..32f)
            assertTrue(layout.tagTop in 12f..(height*.20f))
            assertEquals(minOf(width*.68f,height*.55f,270f),layout.scissorTarget,.01f)
            assertTrue(layout.scissorTarget in 210f..270f)
            assertTrue(layout.tagWidth <= minOf(width*.56f,225f))
            assertEquals(height*.5f,layout.ribbonY,.01f)
            assertEquals(width*.5f,layout.ribbonX,.01f)
            assertTrue(layout.tagLeft+layout.tagWidth <= width-12)
            assertEquals(layout.ribbonY,layout.controlY,.01f)
        }
    }
}
