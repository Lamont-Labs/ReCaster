package com.lamontlabs.recaster.spell

import com.lamontlabs.recaster.ble.Sample
import com.lamontlabs.recaster.ble.WandEvent
import org.junit.Assert.*
import org.junit.Test

class CaptureTimeoutFallbackTest {
    private var now=0L
    private val matches=mutableListOf<SpellMatch>()
    private var rejected=0
    private var reports=0
    private var savedTraces=0
    private var misses=0
    private fun session(matching:Boolean=true):CastingSession {
        val shapes=if(matching) mapOf("Lumos" to "M 0 0 L -10 0") else emptyMap()
        return CastingSession(DirectionalMatcher(GestureLibrary.load(shapes))){matches.add(it)}.also{
            it.clock={now}
            it.onInvalidCapture={rejected++}
            it.onRecognitionReport={reports++}
            it.onTrace={savedTraces++}
            it.onUnrecognized={misses++}
        }
    }
    private fun holdWithMotion(s:CastingSession,start:Int=0) {
        repeat(5){s.accept(WandEvent.Motion(it+start,List(19){Sample(0,0,0,0,0,2048)}))}
        s.accept(WandEvent.Touch(15))
        repeat(6){s.accept(WandEvent.Motion(it+start+5,List(19){Sample(0,0,1600,0,0,2048)}))}
    }
    @Test fun timeoutDoesNotScoreOrSaveARecognizableLocalGesture() {
        val s=session()
        holdWithMotion(s)
        now=8000
        s.timeout();s.flush();s.timeout()
        assertTrue(matches.isEmpty())
        assertEquals(0,reports)
        assertEquals(0,savedTraces)
        assertEquals(1,rejected)
    }
    @Test fun timeoutCannotMarkAValidTraceAsAMissedAttempt() {
        val s=session(false)
        holdWithMotion(s)
        now=8000
        s.timeout();s.flush()
        assertEquals(0,misses)
        assertEquals(1,rejected)
    }
    @Test fun lateEventsStayInactiveUntilARealNewCycle() {
        val s=session()
        holdWithMotion(s)
        now=8000
        s.timeout()
        s.accept(WandEvent.Spell("Lumos"))
        s.accept(WandEvent.Touch(15))
        s.accept(WandEvent.Touch(0))
        s.accept(WandEvent.Spell("Lumos"))
        s.flush()
        assertTrue(matches.isEmpty())
        holdWithMotion(s,11)
        now+=500
        s.accept(WandEvent.Touch(0));s.flush()
        assertEquals(listOf("Lumos"),matches.map{it.name})
        assertFalse(matches.single().firmware)
    }
    @Test fun separatelyConfirmedFirmwareOutcomeIsNotDiscarded() {
        val s=session()
        s.accept(WandEvent.Touch(15))
        s.accept(WandEvent.Spell("Lumos"))
        now=8000
        s.timeout();s.timeout();s.flush()
        assertEquals(listOf("Lumos"),matches.map{it.name})
        assertTrue(matches.single().firmware)
        assertEquals(0,rejected)
        assertEquals(0,savedTraces)
    }
    @Test fun normalReleaseStillRecognizesAndStoresTrace() {
        val s=session()
        holdWithMotion(s)
        now=650
        s.accept(WandEvent.Touch(0));s.flush()
        assertEquals(1,matches.size)
        assertEquals(1,reports)
        assertEquals(1,savedTraces)
        assertEquals(0,rejected)
    }
}
