package com.lamontlabs.recaster.spell

enum class ActiveRecoveryDecision { NONE, RESTORE, CLEAR_STALE, BLOCK }

object CalibrationLifecyclePolicy {
    fun recovery(checkpointExists: Boolean, restoredId: String?, historyValid: Boolean,
                 completedIds: Set<String>, pendingSave: Boolean): ActiveRecoveryDecision = when {
        pendingSave -> ActiveRecoveryDecision.BLOCK
        !checkpointExists -> ActiveRecoveryDecision.NONE
        restoredId.isNullOrBlank() || !historyValid -> ActiveRecoveryDecision.BLOCK
        restoredId in completedIds -> ActiveRecoveryDecision.CLEAR_STALE
        else -> ActiveRecoveryDecision.RESTORE
    }

    fun mayDiscard(explicit: Boolean, blocked: Boolean, interrupted: Boolean, pending: Boolean): Boolean =
        explicit || !(blocked || interrupted || pending)
}
