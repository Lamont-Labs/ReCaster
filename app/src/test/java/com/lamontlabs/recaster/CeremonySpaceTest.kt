package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class CeremonySpaceTest {
    @Test fun smallPhonesStillGetBiggerObjectsThanBuild47() {
        val compact=ceremonyStageMetrics(560)
        assertTrue(compact.wandHeight >= 300)
        assertTrue(compact.crestHeight >= 150)
    }
    @Test fun typicalPhonesGiveTheWandAndCrestMoreOfTheScene() {
        val roomy=ceremonyStageMetrics(760)
        assertTrue(roomy.wandHeight >= 338)
        assertTrue(roomy.crestHeight >= 170)
        assertTrue(roomy.spiritHeight in 200..250)
    }
    @Test fun sortingEmblemsGainSizeWithoutMovingAboveTheBrim() {
        for ((width,height) in listOf(320 to 568,360 to 640,390 to 844,412 to 780,440 to 940)) {
            val sizing=sortingStageMetrics(width,height)
            val build51=minOf(width*.32f,134f)
            assertTrue(sizing.crestSize >= build51*1.60f)
            assertTrue(sizing.crestSize <= 228f)
            val brim=height*.5f-maxOf(height.toFloat(),width*(1749f/899f))*.04f
            assertTrue(sizing.stageHeight+114f-sizing.crestSize > brim)
        }
    }
}
