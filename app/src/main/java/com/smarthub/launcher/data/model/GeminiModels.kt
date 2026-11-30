package com.smarthub.launcher.data.model

enum class GeminiModelOption(val modelId: String, val displayName: String) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen (Fast Default)"),
    ARGON("gemini-4-argon", "Gemini 4 Argon (Reasoning)"),
}

data class GeminiCitation(
    val title: String,
    val url: String,
)

data class GeminiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val toolBadges: List<String> = emptyList(),
    val citations: List<GeminiCitation> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class GeminiConfig(
    val apiKey: String = "",
    val model: GeminiModelOption = GeminiModelOption.HYDROGEN,
    val speakResponses: Boolean = true,
    val enableGoogleSearch: Boolean = true,
)

data class GeminiUiState(
    val config: GeminiConfig = GeminiConfig(),
    val messages: List<GeminiMessage> = emptyList(),
    val isThinking: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val errorMessage: String? = null,
)
