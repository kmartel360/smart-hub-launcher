package com.smarthub.launcher.data.model

data class WakeWordState(
    val enabled: Boolean = false,
    val onlyWhenCharging: Boolean = false,
    val wakePhrase: String = DEFAULT_WAKE_PHRASE,
    val learnedAliases: List<String> = emptyList(),
    val isModelDownloaded: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val modelDownloadProgress: Float = 0f,
    val isListening: Boolean = false,
    val micLevel: Float = 0f,
    val isTeaching: Boolean = false,
    val teachStep: Int = 0, // 0..3
    val teachHeardSamples: List<String> = emptyList(),
    val lastTriggeredAtMillis: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    companion object {
        const val DEFAULT_WAKE_PHRASE = "hey hub"
        const val TEACH_SAMPLE_TARGET = 3
    }
}
