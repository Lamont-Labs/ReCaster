package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class MotionSequenceGateTest {
    @Test fun duplicatesAndStalePacketsDoNotAdvanceSequence() {
        val gate = MotionSequenceGate()
        assertEquals(0, gate.accept(100))
        assertNull(gate.accept(100))
        assertNull(gate.accept(99))
        assertEquals(0, gate.accept(101))
    }
    @Test fun wraparoundAndMissingPackets() {
        val gate = MotionSequenceGate()
        assertEquals(0, gate.accept(65534))
        assertEquals(2, gate.accept(1))
        assertNull(gate.accept(65535))
        assertEquals(0, gate.accept(2))
    }
    @Test fun ambiguousHalfRangeRejected() {
        val gate = MotionSequenceGate()
        gate.accept(0)
        assertNull(gate.accept(32768))
        assertEquals(0, gate.accept(1))
    }
    @Test fun invalidSequencesRejected() {
        val gate = MotionSequenceGate()
        assertNull(gate.accept(-1))
        assertNull(gate.accept(65536))
        assertEquals(0, gate.accept(5))
    }
    @Test fun resetAndIndependentWands() {
        val first = MotionSequenceGate()
        val second = MotionSequenceGate()
        assertEquals(0, first.accept(500))
        assertEquals(0, second.accept(500))
        assertNull(first.accept(500))
        first.reset()
        assertEquals(0, first.accept(1))
        assertNull(second.accept(500))
    }
}
