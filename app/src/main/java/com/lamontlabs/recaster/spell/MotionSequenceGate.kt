package com.lamontlabs.recaster.spell

class MotionSequenceGate {
    private var previous: Int? = null
    /** Returns missing packet count, or null for invalid, duplicate or stale packets. */
    fun accept(sequence: Int): Int? {
        if (sequence !in 0..65535) return null
        val last = previous
        val delta = if (last == null) 1 else (sequence - last) and 65535
        if (delta == 0 || delta >= 32768) return null
        previous = sequence
        return delta - 1
    }
    fun reset() { previous = null }
}
