package com.lamontlabs.recaster.spell

class CalibrationSaveRecovery(private val persist: (CalibrationSession, Long) -> Boolean) {
    private data class Pending(val session: CalibrationSession, val completedAt: Long)
    private var pending: Pending? = null
    val hasPending: Boolean get() = pending != null

    fun submit(session: CalibrationSession, completedAt: Long): Boolean {
        if (session.state != CalibrationSessionState.COMPLETED || completedAt < 0) return false
        if (pending != null) return false
        pending = Pending(session, completedAt)
        return retry()
    }

    fun retry(): Boolean {
        val item = pending ?: return false
        val saved = runCatching { persist(item.session, item.completedAt) }.getOrDefault(false)
        if (saved) pending = null
        return saved
    }
}
