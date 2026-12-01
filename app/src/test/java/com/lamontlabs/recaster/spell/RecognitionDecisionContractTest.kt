package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class RecognitionDecisionContractTest {
    private val path = "M 0 10 L 5 0 L 10 10"
    private val points = GestureReferenceParser.parse("Lumos", path).points
    private val library = GestureLibrary.load(mapOf("Lumos" to path))

    @Test fun acceptedReportAgreesWithMatch() {
        val matcher = DirectionalMatcher(library)
        val report = matcher.diagnose(points)
        assertEquals(RecognitionDecision.ACCEPTED, report.decision)
        assertEquals(report.candidates.first(), matcher.match(points))
        assertTrue(report.elapsedNanos >= 0)
    }

    @Test fun ambiguousReportRetainsCandidatesButNeverCasts() {
        val matcher = DirectionalMatcher(GestureLibrary.load(mapOf("Lumos" to path, "Nox" to path)))
        val report = matcher.diagnose(points)
        assertEquals(RecognitionDecision.AMBIGUOUS, report.decision)
        assertEquals(listOf("Lumos", "Nox"), report.candidates.map { it.name })
        assertNull(matcher.match(points))
    }

    @Test fun distantReportRetainsEvidenceButNeverCasts() {
        val matcher = DirectionalMatcher(library, threshold = 0.000001, maxRotation = 0)
        val trace = points.reversed()
        val report = matcher.diagnose(trace)
        assertEquals(RecognitionDecision.TOO_DISTANT, report.decision)
        assertEquals("Lumos", report.candidates.single().name)
        assertNull(matcher.match(trace))
    }

    @Test fun invalidReportsNeverExposeCandidates() {
        val matcher = DirectionalMatcher(library)
        val invalid = listOf(
            emptyList<ReferencePoint>(),
            listOf(ReferencePoint(0.0, 0.0)),
            List(20) { ReferencePoint(1.0, 1.0) },
            listOf(ReferencePoint(0.0, 0.0), ReferencePoint(Double.POSITIVE_INFINITY, 1.0))
        )
        for (trace in invalid) {
            val report = matcher.diagnose(trace)
            assertEquals(RecognitionDecision.INVALID_OR_EMPTY, report.decision)
            assertTrue(report.candidates.isEmpty())
            assertNull(matcher.match(trace))
        }
    }
}
