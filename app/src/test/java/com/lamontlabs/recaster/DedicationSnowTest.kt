package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class DedicationSnowTest {
    @Test fun deterministicSeedHasThreeBoundedDepthLayers() {
        val far = dedicationSnowParticles(81)
        assertEquals(far, dedicationSnowParticles(81))
        assertNotEquals(far, dedicationSnowParticles(82))
        assertEquals(listOf(76,48,20), far.groupingBy { it.depth }.eachCount().values.toList())
        assertTrue(far.all { it.radiusDp in .16f..3.3f && it.opacity in .06f.. .65f })
    }

    @Test fun nearFlakesFallFasterAndWindDoesNotMoveEveryFlakeTheSame() {
        val flakes = dedicationSnowParticles(81)
        val far = flakes.filter { it.depth == DedicationSnowDepth.FAR }
        val near = flakes.filter { it.depth == DedicationSnowDepth.NEAR }
        assertTrue(near.minOf { it.fallPerSecond } > far.maxOf { it.fallPerSecond })
        fun displacement(f: DedicationFlake) = f.xAt(2f) - f.xAt(0f)
        assertTrue(far.map(::displacement).distinct().size > 15)
    }

    @Test fun wrapOnlyOccursBeyondVisibleSnowAndReadingCorridorStaysClear() {
        val f = dedicationSnowParticles(81).first()
        for (seconds in 0..2000) {
            assertTrue(f.xAt(seconds.toFloat()) in -.09f..1.09f)
            assertTrue(f.yAt(seconds.toFloat()) in -.09f..1.09f)
        }
        assertEquals(0f, dedicationSnowVisibility(.5f,.58f,airy=true), .001f)
        assertEquals(0f, dedicationSnowVisibility(.5f,.85f,airy=true), .001f)
        assertEquals(0f, dedicationSnowVisibility(.5f,.32f,airy=false), .001f)
        assertTrue(dedicationSnowVisibility(.5f,.13f,airy=false) > .8f)
        assertTrue(dedicationSnowVisibility(.04f,.58f,airy=true) > .3f)
    }
}
