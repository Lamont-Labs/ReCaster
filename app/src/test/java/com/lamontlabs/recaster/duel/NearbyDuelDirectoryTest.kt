package com.lamontlabs.recaster.duel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearbyDuelDirectoryTest {
    @Test fun onlyAnonymousGeneratedLabelsAreAccepted() {
        assertEquals("ReCaster-01A2F0", NearbyDuelDirectory.publicLabel("ReCaster-01A2F0"))
        assertEquals("ReCaster-01A2F0 (2)", NearbyDuelDirectory.publicLabel("ReCaster-01A2F0 (2)"))
        assertNull(NearbyDuelDirectory.publicLabel("Jesse's wand"))
        assertNull(NearbyDuelDirectory.publicLabel("ReCaster-01A2F0\nSecret"))
        assertNull(NearbyDuelDirectory.publicLabel("ReCaster-${"A".repeat(128)}"))
    }
}
