package com.lamontlabs.recaster

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WandBadgeWiringTest {
    private fun file(name: String) = File(
        System.getenv("RECASTER_WAND_BADGE_SRC") ?: "src/main/java/com/lamontlabs/recaster", name
    ).readText()
    private val app get() = file("MainActivity.kt")
    private val component get() = file("PolishComponents.kt")
    @Test fun stateComesFromPrimaryReadinessAndStatus() {
        assertTrue("Derive badge from primary status and readiness", app.contains("WandBadgeState.from(wandReady, status, badgeGrip)"))
    }
    @Test fun spellbookBranchHasSharedPinnedBadge() {
        val start=app.indexOf("if(page!=\"Spells\" && page!=\"Profile\") BrassMasthead")
        assertTrue(start>=0)
        assertTrue(app.substring(start, start+420).contains("WandStatusBadge(wandBadgeState)"))
    }
    @Test fun commonMastheadUsesSameBadge() {
        val from=component.indexOf("internal fun BrassMasthead")
        assertTrue(from>=0 && component.substring(from).contains("WandStatusBadge(wandState)"))
    }
    @Test fun statusIsAnnouncedAsTextAndNotByColorAlone() {
        val pattern=Regex("fun WandStatusBadge[\\s\\S]+?LiveRegionMode\\.Polite[\\s\\S]+?Text\\(state\\.label")
        assertTrue(pattern.containsMatchIn(component))
    }
    @Test fun badgeHasReadinessTintsAndADistinctGlyphForEveryState() {
        val badge=component.substringAfter("internal fun WandStatusBadge").substringBefore("internal fun BrassMasthead")
        assertTrue(badge.contains("WandBadgeState.READY -> SignalMood.READY.tint") &&
            badge.contains("WandBadgeState.PREPARING -> SignalMood.ACTION.tint"))
        assertTrue(badge.contains("ReCasterIcon(when (state)"))
        val icons = mapOf("READY" to "WAND_READY", "PREPARING" to "WAND_WAIT",
            "OFFLINE" to "WAND_OFF", "GRIP" to "WAND_GRIP")
        icons.forEach { (state, icon) ->
            assertTrue("$state should present its own wand silhouette",
                badge.contains("WandBadgeState.$state -> Insignia.$icon"))
        }
    }
}
