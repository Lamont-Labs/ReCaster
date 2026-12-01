package com.lamontlabs.recaster.spell

import org.junit.Assert.*
import org.junit.Test

class RecognitionBoundaryTest {
    private val path = "M 0 10 L 5 0 L 10 10"
    private val points = GestureReferenceParser.parse("Lumos", path).points
    private val library = GestureLibrary.load(mapOf("Lumos" to path))

    @Test fun exactDistanceThresholdIsInclusive() {
        val trace = points.reversed()
        val distance = DirectionalMatcher(library, maxRotation = 0).rank(trace).single().distance
        assertTrue(distance.isFinite() && distance > 0)
        assertEquals(RecognitionDecision.ACCEPTED,
            DirectionalMatcher(library, threshold = distance, maxRotation = 0).diagnose(trace).decision)
        assertEquals(RecognitionDecision.TOO_DISTANT,
            DirectionalMatcher(library, threshold = Math.nextDown(distance), maxRotation = 0).diagnose(trace).decision)
    }

    @Test fun candidateOrderingDoesNotDependOnLibraryInsertionOrder() {
        val first = DirectionalMatcher(GestureLibrary.load(linkedMapOf("Lumos" to path, "Nox" to path)))
        val second = DirectionalMatcher(GestureLibrary.load(linkedMapOf("Nox" to path, "Lumos" to path)))
        assertEquals(first.rank(points), second.rank(points))
        assertEquals(RecognitionDecision.AMBIGUOUS, first.diagnose(points).decision)
        assertEquals(RecognitionDecision.AMBIGUOUS, second.diagnose(points).decision)
    }

    @Test fun disabledRotationReportsZeroCorrection() {
        val matcher = DirectionalMatcher(library, maxRotation = 0)
        assertEquals(0, matcher.rank(points).single().rotationDegrees)
    }

    @Test fun invalidConfigurationFailsImmediately() {
        val invalid = listOf<() -> DirectionalMatcher>(
            { DirectionalMatcher(library, threshold = Double.NaN) },
            { DirectionalMatcher(library, threshold = 0.0) },
            { DirectionalMatcher(library, margin = Double.POSITIVE_INFINITY) },
            { DirectionalMatcher(library, margin = -1.0) },
            { DirectionalMatcher(library, maxRotation = 21) },
            { DirectionalMatcher(library, maxRotation = 7) }
        )
        for (construct in invalid) {
            try {
                construct()
                fail("Invalid matcher configuration was accepted")
            } catch (_: IllegalArgumentException) {
                // Expected constructor rejection.
            }
        }
    }
}
