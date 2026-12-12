package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class CastingHelpWiringTest {
    private fun file(name: String) = File(
        System.getenv("RECASTER_CASTING_HELP_SRC") ?: "src/main/java/com/lamontlabs/recaster",
        name
    ).readText()
    private val app get() = file("MainActivity.kt")
    private val lesson get() = file("FirstCastLesson.kt")

    @Test fun detailsOfferHelpAfterGuideEvenWhenSpellIsLocked() {
        val guide = app.indexOf("item(key = \"spell-guide\")")
        val help = app.indexOf("item(key = \"spell-casting-help\")")
        val practice = app.indexOf("if (journey.unlocked) item(key = \"spell-practice\")")
        assertTrue(guide >= 0 && help > guide && practice > help)
    }

    @Test fun helpResetsExistingLessonWithoutStartingHardware() {
        val help = app.substringAfter("item(key = \"spell-casting-help\")", "")
            .substringBefore("if (journey.unlocked)")
        val steps = listOf("lessonOriginSpell=entry.name", "ceremonyStage=CeremonyStage.SHOP",
            "lessonResult=LessonResult.WAITING", "page=\"Tutorial\"")
        assertTrue(steps.zipWithNext().all { (a, b) -> help.indexOf(a) >= 0 &&
            help.indexOf(a) < help.indexOf(b) })
        assertTrue(!help.contains("transport.") && !help.contains("playHardware") && !help.contains("startScan"))
    }

    @Test fun hardwareBackAndAccessibleButtonReturnToRememberedSpell() {
        assertTrue(lesson.contains("OutlinedButton(onClick = onReturnToSpell") &&
            lesson.contains("Text(\"Back to \$originSpell\")"))
        assertTrue(app.contains("lessonOriginSpell by rememberSaveable") &&
            app.contains("BackHandler(enabled=page==\"Tutorial\" && lessonOriginSpell.isNotBlank()) { returnToLessonSpell() }"))
        val returnTo = app.substringAfter("fun returnToLessonSpell()", "").substringBefore("fun returnFromLessonDevices")
        assertTrue(returnTo.contains("val origin=lessonOriginSpell") &&
            returnTo.contains("selectedSpell=origin") && returnTo.contains("page=\"Spells\""))
    }

    @Test fun devicesRoundTripPreservesLessonStageAndOrigin() {
        assertTrue(app.contains("onConnect={devicesFromLesson=true;atlasDeviceTab=AtlasDeviceTab.WAND;page=\"Devices\"}") &&
            app.contains("BackHandler(enabled=page==\"Devices\" && devicesFromLesson) { returnFromLessonDevices() }") &&
            app.contains("fun returnFromLessonDevices() { devicesFromLesson=false; page=\"Tutorial\" }") &&
            app.contains("Text(\"Back to wand tutorial\")"))
    }

    @Test fun ordinaryNavigationClearsStaleLessonEntry() {
        assertTrue(app.contains("fun leaveLessonNavigation() { lessonOriginSpell=\"\"; devicesFromLesson=false }") &&
            app.contains("onHome={leaveLessonNavigation();page=\"Home\"}") &&
            app.contains("onProfile={leaveLessonNavigation();page=\"Profile\"}") &&
            Regex("ArcaneDock\\(page\\) \\{ destination ->\\s+leaveLessonNavigation").containsMatchIn(app))
    }

    @Test fun firstCastRemainsLiveLumosWithOfflineMovementStudy() {
        assertTrue(lesson.contains("Study the movement now; connect your wand to finish.") &&
            lesson.contains("MovementGuidePanel(\"Lumos\")") &&
            lesson.contains("LiveLessonTrace(trace, liveMotion)") &&
            app.contains("onStudy={leaveLessonNavigation();selectedSpell=\"Lumos\";page=\"Spells\"}"))
    }
}
