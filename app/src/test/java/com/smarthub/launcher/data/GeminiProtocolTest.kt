package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.GeminiModelOption
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiProtocolTest {

    @Test
    fun stripMarkdownForSpeech_cleansLinksAndFormatting() {
        val raw = "**48 teaspoons** make 1 US cup. See [USDA guide](https://example.com) for `details`."
        assertEquals(
            "48 teaspoons make 1 US cup. See USDA guide for details.",
            GeminiProtocol.stripMarkdownForSpeech(raw),
        )
    }

    @Test
    fun geminiModels_useCurrentGemini4Identifiers() {
        assertEquals("gemini-4-hydrogen", GeminiModelOption.HYDROGEN.modelId)
        assertEquals("gemini-4-argon", GeminiModelOption.ARGON.modelId)
        assertEquals("https://generativelanguage.googleapis.com/v1/interactions", GeminiProtocol.INTERACTIONS_URL)
    }
}
