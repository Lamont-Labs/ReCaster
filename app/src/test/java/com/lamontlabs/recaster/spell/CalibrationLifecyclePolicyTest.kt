package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class CalibrationLifecyclePolicyTest {
    private fun decide(exists: Boolean = true, id: String? = "one", valid: Boolean = true,
                       completed: Set<String> = emptySet(), pending: Boolean = false) =
        CalibrationLifecyclePolicy.recovery(exists, id, valid, completed, pending)

    @Test fun absentCheckpointNeedsNoRecovery() {
        assertEquals(ActiveRecoveryDecision.NONE, decide(exists = false, id = null))
    }
    @Test fun validUnfinishedCheckpointRestores() {
        assertEquals(ActiveRecoveryDecision.RESTORE, decide())
    }
    @Test fun completedIdentityClearsStaleCheckpoint() {
        assertEquals(ActiveRecoveryDecision.CLEAR_STALE, decide(completed = setOf("one")))
    }
    @Test fun unreadableCheckpointBlocks() {
        assertEquals(ActiveRecoveryDecision.BLOCK, decide(id = null))
    }
    @Test fun invalidHistoryBlocksEvenMatchingIdentity() {
        assertEquals(ActiveRecoveryDecision.BLOCK, decide(valid = false, completed = setOf("one")))
    }
    @Test fun pendingSaveTakesPriority() {
        assertEquals(ActiveRecoveryDecision.BLOCK, decide(pending = true))
    }
    @Test fun implicitCancellationCannotDiscardProtectedCheckpoint() {
        for (blocked in listOf(false, true))
            for (interrupted in listOf(false, true))
                for (pending in listOf(false, true)) {
                    assertEquals(!(blocked || interrupted || pending),
                        CalibrationLifecyclePolicy.mayDiscard(false, blocked, interrupted, pending))
                    assertTrue(CalibrationLifecyclePolicy.mayDiscard(true, blocked, interrupted, pending))
                }
    }
}
