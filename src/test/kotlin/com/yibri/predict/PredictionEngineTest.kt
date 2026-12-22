package com.yibri.predict

import org.junit.Assert.*
import org.junit.Test

class PredictionEngineTest {
    @Test
    fun ranksRepeatedAndNearbyFragments() {
        val candidates = listOf(
            PredictionCandidate("log.warn(message);", 1, 0),
            PredictionCandidate("log.info(message);", 3, 0),
            PredictionCandidate("log.debug(message);", 1, 1),
        )
        assertEquals("debug(message);", PredictionEngine.predict("log.", "", "", candidates))
        assertEquals("info(message);", PredictionEngine.predict("log.", "", "", candidates.take(2)))
    }

    @Test
    fun returnsOnlyMissingTextWithDestinationIndentation() {
        val candidates = listOf(PredictionCandidate("if (user == null) {\n    return;\n}", 1, 0))
        assertEquals("user == null) {\n        return;\n    }", PredictionEngine.predict("if (", "    ", "", candidates))
    }

    @Test
    fun preservesExistingClosingCharacters() {
        val candidates = listOf(PredictionCandidate("System.out.println(message);", 1, 0))
        assertEquals("message", PredictionEngine.predict("System.out.println(", "", ");", candidates))
        assertNull(PredictionEngine.predict("System.out.println(", "", "other);", candidates))
    }

    @Test
    fun suppressesUnmatchedOrOversizedCandidates() {
        val candidates = listOf(
            PredictionCandidate("for (int i = 0; i < 10; i++) {\n" + "    work();\n".repeat(7) + "}", 1, 0),
            PredictionCandidate("return;", 9, 0),
        )
        assertNull(PredictionEngine.predict("fo", "", "", candidates))
        assertNull(PredictionEngine.predict("while", "", "", candidates))
        assertNull(PredictionEngine.predict("", "", "", candidates))
        assertNull(PredictionEngine.predict("return;", "", "", candidates))
    }

    @Test
    fun enforcesLengthAfterIndentation() {
        val candidates = listOf(PredictionCandidate("if (ready) {\n    work();\n}", 1, 0))
        assertNull(PredictionEngine.predict("if", " ".repeat(200), "", candidates))
    }

    @Test
    fun resolvesTiesDeterministically() {
        val candidates = listOf(PredictionCandidate("fooB();", 1, 0), PredictionCandidate("fooA();", 1, 0))
        assertEquals("A();", PredictionEngine.predict("foo", "", "", candidates))
        assertEquals("A();", PredictionEngine.predict("foo", "", "", candidates.reversed()))
    }
}
