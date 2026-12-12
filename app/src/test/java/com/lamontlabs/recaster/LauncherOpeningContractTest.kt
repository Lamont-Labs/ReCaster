package com.lamontlabs.recaster

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Activity wiring checks; these do not emulate the Android task lifecycle. */
class LauncherOpeningContractTest {
    private val source = File("src/main/java/com/lamontlabs/recaster/MainActivity.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val enter = source.substringAfter("GrimoireOpening(onEnter={").substringBefore("})")

    @Test fun launcherCanDeliverAnExplicitWarmIntent() {
        assertTrue(manifest.contains("android:launchMode=\"singleTop\""))
        assertTrue(source.contains("intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)"))
    }
    @Test fun ordinaryResumeDoesNotReplayTheOpening() {
        assertFalse(source.substringAfter("override fun onResume()").substringBefore("override fun onStop").contains("showLauncherOpening"))
    }
    @Test fun coldLaunchDefaultsToTheOpeningAndRecreationRestoresVisibility() {
        assertTrue(source.contains("showLauncherOpening by mutableStateOf(true)"))
        assertTrue(source.contains("getBoolean(\"launcher_opening_visible\", true)"))
        assertTrue(source.contains("putBoolean(\"launcher_opening_visible\", showLauncherOpening)"))
    }
    @Test fun anExplicitWelcomeReplayStillOpensTheGrimoire() {
        assertTrue(source.contains("showLauncherOpening || onboarding==0"))
        assertTrue(source.contains("onClick={onboarding=0}"))
    }
    @Test fun enteringMovesFirstTimeOnboardingForwardOnce() {
        assertTrue(enter.contains("showLauncherOpening=false"))
        assertTrue(enter.contains("if(onboarding==0) onboarding=1"))
        assertFalse(enter.contains("onboarding++"))
    }
    @Test fun dismissingWarmOpeningDoesNotRedirectDevicesOrTutorialToSpellbook() {
        assertFalse(Regex("\\bpage\\s*=").containsMatchIn(enter))
    }
    @Test fun routeContentHasSaveableStateOwnerOutsideTheOpening() {
        val stateOwner = source.indexOf("val routeStates = rememberSaveableStateHolder()")
        val gate = source.indexOf("if(showLauncherOpening || onboarding==0)")
        val content = source.indexOf("routeStates.SaveableStateProvider(")
        val routeSelection = source.indexOf("var selectedSpell by rememberSaveable")
        assertTrue(stateOwner >= 0 && stateOwner < gate && gate < content && content < routeSelection)
    }
}
