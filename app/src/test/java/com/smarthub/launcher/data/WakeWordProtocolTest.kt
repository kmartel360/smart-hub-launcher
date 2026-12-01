package com.smarthub.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeWordProtocolTest {

    @Test
    fun normalizePhrase_stripsPunctuationAndCollapsesSpaces() {
        assertEquals("hey hub", WakeWordProtocol.normalizePhrase("  Hey,   Hub!! "))
        assertEquals("hey lenovo", WakeWordProtocol.normalizePhrase("HEY LENOVO?"))
    }

    @Test
    fun buildVoskGrammarJson_includesCanonicalAliasesAndUnknownRejector() {
        val grammar = WakeWordProtocol.buildVoskGrammarJson(
            wakePhrase = "Hey Hub",
            learnedAliases = listOf("a hub", "hey have", "hey hub"),
        )
        assertTrue(grammar.contains("\"hey hub\""))
        assertTrue(grammar.contains("\"a hub\""))
        assertTrue(grammar.contains("\"hey have\""))
        assertTrue(grammar.contains("\"[unk]\""))
    }

    @Test
    fun matchesWakeWord_matchesPartialAndFinalAndRejectsUnrelatedOrUnk() {
        val aliases = listOf("a hub")
        assertTrue(WakeWordProtocol.matchesWakeWord("""{"partial":"hey hub"}""", "hey hub", aliases))
        assertTrue(WakeWordProtocol.matchesWakeWord("""{"text":"a hub"}""", "hey hub", aliases))
        assertTrue(WakeWordProtocol.matchesWakeWord("""{"text":"[unk] hey hub"}""", "hey hub", aliases))
        assertFalse(WakeWordProtocol.matchesWakeWord("""{"partial":"[unk]"}""", "hey hub", aliases))
        assertFalse(WakeWordProtocol.matchesWakeWord("""{"text":"hello world"}""", "hey hub", aliases))
    }

    @Test
    fun extractLearnedAliases_keepsDistinctCompactVariants() {
        val learned = WakeWordProtocol.extractLearnedAliases(
            wakePhrase = "hey hub",
            heardSamples = listOf("hey hub", "a hub", "hey have", "a hub", "this is way too long of a sentence for a wake word"),
        )
        assertEquals(listOf("a hub", "hey have"), learned)
    }
}
