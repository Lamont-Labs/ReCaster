package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.*
import org.junit.Assert.*
import org.junit.Test

class PhysicalScoringIntegrationTest {
    private class Harness {
        private val stats = mutableMapOf<Pair<String, PracticeSource>, PracticeStats>()
        val training = Training(object : ProgressStore {
            override fun read(spell: String, source: PracticeSource) = stats[spell to source] ?: PracticeStats()
            override fun write(spell: String, source: PracticeSource, stats: PracticeStats) {
                this@Harness.stats[spell to source] = stats
            }
        })
        val practice = PhysicalPractice(training)
        val guided = CalibrationSession.start("Lumos", 3)
        private fun score(match: SpellMatch?) {
            val result = practice.finish(match) ?: return
            if (guided.record(result) && guided.state == CalibrationSessionState.ACTIVE) practice.arm(guided.target)
        }
        val casting = CastingSession(DirectionalMatcher(GestureLibrary.load(emptyMap()))) { score(it) }
        private var castingTime=0L
        init {
            casting.clock={castingTime}
            practice.arm("Lumos")
            casting.onUnrecognized = { score(null) }
        }
        fun firmwareCycle(name: String) {
            casting.accept(WandEvent.Touch(15))
            repeat(3) { casting.accept(WandEvent.Spell(name)) }
            castingTime+=500
            repeat(3) { casting.accept(WandEvent.Touch(0)); casting.flush() }
        }
        fun motionCycle(gap: Boolean) {
            repeat(5) { casting.accept(WandEvent.Motion(it, List(19) { Sample(0,0,0,0,0,2048) })) }
            casting.accept(WandEvent.Touch(15))
            repeat(6) { casting.accept(WandEvent.Motion(it + if (gap) 6 else 5, List(19) { Sample(0,0,1600,0,0,2048) })) }
            castingTime+=500
            casting.accept(WandEvent.Touch(0))
            casting.flush()
            casting.flush()
        }
    }
    @Test fun duplicateFirmwareCannotConsumeRearmedGuidedAttempts() {
        val h = Harness()
        h.firmwareCycle("Lumos")
        assertEquals(PhysicalCalibrationSummary(1,1), h.guided.summary)
        h.firmwareCycle("Nox")
        h.firmwareCycle("Lumos")
        h.firmwareCycle("Lumos")
        assertEquals(PhysicalCalibrationSummary(3,2), h.guided.summary)
        assertEquals(PracticeStats(3,2), h.training.stats("Lumos", PracticeSource.PHYSICAL))
        assertEquals(PracticeStats(), h.training.stats("Lumos", PracticeSource.SIMULATED))
    }
    @Test fun interruptedMotionDoesNotAdvancePractice() {
        val h = Harness()
        h.motionCycle(true)
        assertEquals(PhysicalCalibrationSummary(0,0), h.guided.summary)
        assertEquals(PracticeStats(), h.training.stats("Lumos", PracticeSource.PHYSICAL))
        assertEquals("Lumos", h.practice.target)
    }
    @Test fun validUnmatchedMotionScoresOneMiss() {
        val h = Harness()
        h.motionCycle(false)
        assertEquals(PhysicalCalibrationSummary(1,0), h.guided.summary)
        assertEquals(PracticeStats(1,0), h.training.stats("Lumos", PracticeSource.PHYSICAL))
    }
}
