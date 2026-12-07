package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class GripIndicatorWiringTest {
    private fun file(name:String)=File(
        System.getenv("RECASTER_GRIP_SRC") ?: "src/main/java/com/lamontlabs/recaster",name
    ).readText()
    private val app get()=file("MainActivity.kt")
    private val design get()=file("PolishComponents.kt")
    @Test fun blueUsesDedicatedLabelAndSameAccessibleBadge() {
        assertTrue(design.contains("WandBadgeState.GRIP -> Color(0xFFA2D8FF)") &&
            file("WandBadgeState.kt").contains("GRIP(\"Grip ready\")") &&
            design.contains("liveRegion = LiveRegionMode.Polite"))
    }
    @Test fun onlyPrimaryWandEventsSetBadgeGripFromCurrentReadiness() {
        val trigger="badgeGrip=badgeGrip.onTouch(wandReady,event.mask)"
        assertTrue(app.indexOf(trigger)>app.indexOf("fun receiveEvent(event:WandEvent)") &&
            app.split(trigger).size==2)
    }
    @Test fun castCompletionAndTimeoutEndTheDisplayGate() {
        val result=app.substringAfter("fun showCastResult").substringBefore("private var calibrationQuality")
        val timeout=app.substringAfter("private val castTimeout").substringBefore("private var primaryHeld")
        assertTrue(result.contains("badgeGrip=badgeGrip.finish()") &&
            timeout.contains("badgeGrip=badgeGrip.finish()"))
    }
    @Test fun linkOrForegroundResetAndTemplateResetCancelStaleGrip() {
        val reset=app.substringAfter("fun resetMotion()").substringBefore("fun receiveEvent")
        val reload=app.substringAfter("fun reloadReferences()").substringBefore("val records=references.records()")
        assertTrue(reset.contains("badgeGrip=PrimaryGripBadge.IDLE") &&
            reload.contains("badgeGrip=badgeGrip.finish()") &&
            app.substringAfter("override fun onStop()").contains("resetMotion()"))
    }
    @Test fun pinnedHeaderAndTwoLessonTrailsUseSameLiveState() {
        assertTrue(app.contains("WandBadgeState.from(wandReady, status, badgeGrip)") &&
            app.contains("gripReady=wandBadgeState==WandBadgeState.GRIP") &&
            app.contains("liveTrace, wandReady, primaryMotion, wandBadgeState==WandBadgeState.GRIP") &&
            app.contains("WandStatusBadge(wandBadgeState)"))
    }
}
