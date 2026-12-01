package com.lamontlabs.recaster.spell

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class CalibrationHistoryTest {
    private val values = mutableMapOf<String, Any>()
    private val prefs = Proxy.newProxyInstance(SharedPreferences::class.java.classLoader,
        arrayOf(SharedPreferences::class.java)) { _, method, args ->
        when (method.name) {
            "getString", "getInt" -> values[args!![0] as String] ?: args[1]
            "edit" -> {
                val pending = mutableMapOf<String, Any>()
                Proxy.newProxyInstance(SharedPreferences.Editor::class.java.classLoader,
                    arrayOf(SharedPreferences.Editor::class.java)) { proxy, edit, inputs ->
                    when (edit.name) {
                        "putString", "putInt" -> { pending[inputs!![0] as String] = inputs[1]!!; proxy }
                        "commit" -> { values.putAll(pending); true }
                        else -> error(edit.name)
                    }
                }
            }
            else -> error(method.name)
        }
    } as SharedPreferences

    private fun completed(): CalibrationSession = CalibrationSession.start("Lumos", 1).also {
        it.record(PhysicalPracticeResult("Lumos", PracticeStats(1, 1), true, false))
    }

    @Test fun roundTripAndDuplicatePrevention() {
        val session = completed()
        assertTrue(CalibrationHistory(prefs).append(session, 123L))
        assertTrue(CalibrationHistory(prefs).append(session, 456L))
        val record = CalibrationHistory(prefs).read().single()
        assertEquals(session.id, record.id)
        assertEquals(123L, record.completedAt)
        assertEquals(session.summary, record.summary)
    }

    @Test fun retainsLatestTwoHundred() {
        val history = CalibrationHistory(prefs)
        repeat(201) { assertTrue(history.append(completed(), it.toLong())) }
        assertEquals(200, history.read().size)
        assertEquals(1L, history.read().first().completedAt)
        assertEquals(200L, history.read().last().completedAt)
    }

    @Test fun legacyRecordWithoutIdRemainsReadable() {
        values["sessions"] = """[{"target":"Lumos","completedAt":1,"attempts":10,"successes":7}]"""
        val history = CalibrationHistory(prefs)
        assertEquals(PhysicalCalibrationSummary(10, 7), history.read().single().summary)
        assertTrue(history.append(completed(), 2))
        assertEquals(2, history.read().size)
    }

    @Test fun malformedPayloadIsNotOverwritten() {
        values["sessions"] = "broken"
        val history = CalibrationHistory(prefs)
        assertTrue(history.read().isEmpty())
        assertFalse(history.append(completed(), 1))
        assertEquals("broken", values["sessions"])
    }

    @Test fun unsupportedSchemaIsNotOverwritten() {
        values["schema_version"] = 2
        val history = CalibrationHistory(prefs)
        assertTrue(history.read().isEmpty())
        assertFalse(history.append(completed(), 1))
        assertEquals(2, values["schema_version"])
    }

    @Test fun incompleteSessionIsNotPersisted() {
        assertFalse(CalibrationHistory(prefs).append(CalibrationSession.start("Lumos"), 1))
        assertTrue(values.isEmpty())
    }
    @Test fun partialCorruptionBlocksAppendWithoutDataLoss() {
        val raw = """[{"target":"Lumos","completedAt":1,"attempts":10,"successes":7},{}]"""
        values["sessions"] = raw
        val history = CalibrationHistory(prefs)
        assertEquals("invalid_or_excess_records", history.integrityStatus())
        assertFalse(history.append(completed(), 2))
        assertEquals(raw, values["sessions"])
    }

    @Test fun duplicateStoredIdsBlockAppend() {
        val item = """{"target":"Lumos","completedAt":1,"attempts":10,"successes":7,"id":"same"}"""
        values["sessions"] = "[$item,$item]"
        val history = CalibrationHistory(prefs)
        assertEquals("invalid_or_excess_records", history.integrityStatus())
        assertFalse(history.append(completed(), 2))
    }

    @Test fun emptyStorageIsValid() {
        assertEquals("valid", CalibrationHistory(prefs).integrityStatus())
    }
}
