package com.lamontlabs.recaster

import org.junit.Assert.*
import org.junit.Test

class CeremonySpaceTest {
    @Test fun smallPhonesStillGetBiggerObjectsThanBuild47() {
        val compact=ceremonyStageMetrics(560)
        assertTrue(compact.wandHeight >= 300)
        assertTrue(compact.crestHeight >= 150)
        assertTrue(compact.hatHeight >= 112)
    }
    @Test fun typicalPhonesGiveTheWandAndCrestMoreOfTheScene() {
        val roomy=ceremonyStageMetrics(760)
        assertTrue(roomy.wandHeight >= 338)
        assertTrue(roomy.crestHeight >= 170)
        assertTrue(roomy.hatHeight < roomy.crestHeight)
        assertTrue(roomy.spiritHeight in 200..250)
    }
}
