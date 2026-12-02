package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.GeminiCitation
import com.smarthub.launcher.data.model.GeminiConfig
import com.smarthub.launcher.data.model.GeminiMessage
import com.smarthub.launcher.data.model.GeminiModelOption
import com.smarthub.launcher.data.model.GeminiUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val Context.geminiPrefsStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_gemini")

/**
 * Callback interface bridging Gemini tool calls directly to Smart Hub capabilities.
 */
interface SmartHubToolExecutor {
    suspend fun executeTool(name: String, args: JSONObject): Pair<String, String> // (jsonResult, userBadge)
}

/**
 * Pure helper for building & parsing Gemini Interactions API (`v1`) payloads.
 */
object GeminiProtocol {
    const val INTERACTIONS_URL = "https://generativelanguage.googleapis.com/v1/interactions"

    fun buildToolsJson(enableGoogleSearch: Boolean): JSONArray {
        val arr = JSONArray()
        if (enableGoogleSearch) {
            arr.put(JSONObject().put("type", "google_search"))
        }
        arr.put(
            functionDef(
                name = "play_music",
                description = "Play a song, artist, album, or genre on Spotify or YouTube Music.",
                properties = mapOf(
                    "query" to ("string" to "What to play, e.g. 'chill lo-fi beats' or 'Daft Punk'"),
                    "service" to ("string" to "Preferred app: 'spotify', 'youtube_music', or 'any'"),
                ),
                required = listOf("query"),
            ),
        )
        arr.put(
            functionDef(
                name = "control_media",
                description = "Control current media playback, speaker volume, or show/hide live synced lyrics on the Music dashboard.",
                properties = mapOf(
                    "action" to ("string" to "One of: play, pause, toggle, next, previous, volume_up, volume_down, set_volume, show_lyrics, show_up_next"),
                    "volume_percent" to ("integer" to "Optional volume 0 to 100 when action is set_volume"),
                ),
                required = listOf("action"),
            ),
        )
        arr.put(
            functionDef(
                name = "set_timer",
                description = "Start a countdown timer on the tablet display.",
                properties = mapOf(
                    "minutes" to ("integer" to "Duration in minutes (1 to 180)"),
                    "label" to ("string" to "Short label for the timer, e.g. 'Pasta' or 'Tea'"),
                ),
                required = listOf("minutes"),
            ),
        )
        arr.put(
            functionDef(
                name = "control_smart_home",
                description = "Control a smart home light, switch, scene, lock, or thermostat.",
                properties = mapOf(
                    "device_name" to ("string" to "Friendly name of the device, e.g. 'Living Room Lights' or 'Thermostat'"),
                    "action" to ("string" to "One of: toggle, on, off, set_brightness, warmer, cooler"),
                    "brightness_percent" to ("integer" to "0 to 100 when setting brightness"),
                ),
                required = listOf("device_name", "action"),
            ),
        )
        arr.put(
            functionDef(
                name = "add_task",
                description = "Add a reminder or task to the user's Google Tasks / Smart Hub task list.",
                properties = mapOf(
                    "title" to ("string" to "Reminder text"),
                ),
                required = listOf("title"),
            ),
        )
        arr.put(
            functionDef(
                name = "create_calendar_event",
                description = "Create a new event on the user's Google Calendar using ISO-8601 date-time with timezone offset based on the current local time.",
                properties = mapOf(
                    "title" to ("string" to "Event title, e.g. 'Dentist Appointment'"),
                    "start_iso" to ("string" to "ISO-8601 start date-time with offset, e.g. '2026-12-03T14:00:00-05:00'"),
                    "duration_minutes" to ("integer" to "Optional duration in minutes (default 60)"),
                    "description" to ("string" to "Optional notes or location"),
                ),
                required = listOf("title", "start_iso"),
            ),
        )
        arr.put(
            functionDef(
                name = "check_emails",
                description = "Check recent unread or important emails from the user's Gmail inbox and summarize them concisely.",
                properties = mapOf(
                    "query" to ("string" to "Optional Gmail search query, default 'is:unread in:inbox'"),
                    "max_results" to ("integer" to "How many emails to inspect (1 to 8, default 5)"),
                ),
                required = emptyList(),
            ),
        )
        arr.put(
            functionDef(
                name = "get_hub_snapshot",
                description = "Read live tablet context: weather, upcoming Google Calendar events, tasks, active song, and smart home devices.",
                properties = emptyMap(),
                required = emptyList(),
            ),
        )
        arr.put(
            functionDef(
                name = "open_app",
                description = "Launch an installed Android app on the tablet by name.",
                properties = mapOf(
                    "app_name" to ("string" to "App name, e.g. 'YouTube', 'Chrome', 'Spotify'"),
                ),
                required = listOf("app_name"),
            ),
        )
        arr.put(
            functionDef(
                name = "enter_ambient_mode",
                description = "Switch the tablet into full-screen Ambient Clock display mode.",
                properties = emptyMap(),
                required = emptyList(),
            ),
        )
        return arr
    }

    private fun functionDef(
        name: String,
        description: String,
        properties: Map<String, Pair<String, String>>,
        required: List<String>,
    ): JSONObject {
        val propsObj = JSONObject()
        properties.forEach { (propName, spec) ->
            propsObj.put(
                propName,
                JSONObject()
                    .put("type", spec.first)
                    .put("description", spec.second),
            )
        }
        val reqArr = JSONArray()
        required.forEach { reqArr.put(it) }

        val params = JSONObject()
            .put("type", "object")
            .put("properties", propsObj)
        if (required.isNotEmpty()) {
            params.put("required", reqArr)
        }

        return JSONObject()
            .put("type", "function")
            .put("name", name)
            .put("description", description)
            .put("parameters", params)
    }

    fun stripMarkdownForSpeech(text: String): String {
        return text
            .replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
            .replace(Regex("""[*_`#>]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}

class GeminiAssistantRepository(private val context: Context) {

    private object Keys {
        val API_KEY = stringPreferencesKey("gemini_api_key")
        val MODEL = stringPreferencesKey("gemini_model")
        val SPEAK = booleanPreferencesKey("gemini_speak_responses")
        val GOOGLE_SEARCH = booleanPreferencesKey("gemini_google_search")
    }

    private val _state = MutableStateFlow(GeminiUiState())
    val state: StateFlow<GeminiUiState> = _state.asStateFlow()

    private var previousInteractionId: String? = null

    val configFlow = context.geminiPrefsStore.data.map { prefs ->
        val model = prefs[Keys.MODEL]?.let { id ->
            GeminiModelOption.entries.firstOrNull { it.modelId == id || it.name == id }
        } ?: GeminiModelOption.HYDROGEN

        GeminiConfig(
            apiKey = prefs[Keys.API_KEY].orEmpty(),
            model = model,
            speakResponses = prefs[Keys.SPEAK] ?: true,
            enableGoogleSearch = prefs[Keys.GOOGLE_SEARCH] ?: true,
        )
    }

    suspend fun initialize() {
        val cfg = configFlow.first()
        _state.update { it.copy(config = cfg) }
    }

    suspend fun saveApiKey(apiKey: String) {
        val clean = apiKey.trim()
        context.geminiPrefsStore.edit { it[Keys.API_KEY] = clean }
        _state.update { it.copy(config = it.config.copy(apiKey = clean), errorMessage = null) }
    }

    suspend fun setModel(option: GeminiModelOption) {
        context.geminiPrefsStore.edit { it[Keys.MODEL] = option.modelId }
        _state.update { it.copy(config = it.config.copy(model = option)) }
    }

    suspend fun setSpeakResponses(enabled: Boolean) {
        context.geminiPrefsStore.edit { it[Keys.SPEAK] = enabled }
        _state.update { it.copy(config = it.config.copy(speakResponses = enabled)) }
    }

    suspend fun setGoogleSearchEnabled(enabled: Boolean) {
        context.geminiPrefsStore.edit { it[Keys.GOOGLE_SEARCH] = enabled }
        _state.update { it.copy(config = it.config.copy(enableGoogleSearch = enabled)) }
    }

    fun updateVoiceStatus(isListening: Boolean, partial: String = "", isSpeaking: Boolean = _state.value.isSpeaking) {
        _state.update {
            it.copy(
                isListening = isListening,
                partialTranscript = partial,
                isSpeaking = isSpeaking,
            )
        }
    }

    fun updateSpeakingStatus(isSpeaking: Boolean) {
        _state.update { it.copy(isSpeaking = isSpeaking) }
    }

    fun resetConversation() {
        previousInteractionId = null
        _state.update { it.copy(messages = emptyList(), errorMessage = null, partialTranscript = "") }
    }

    /**
     * Appends an instant local/offline command exchange into the assistant transcript so
     * users get both visual text confirmation and vocal speaker feedback without an API key.
     */
    fun recordLocalExchange(
        userPrompt: String,
        replyText: String,
        actionBadges: List<String> = emptyList(),
    ) {
        val cleanPrompt = userPrompt.trim()
        val cleanReply = replyText.trim()
        if (cleanPrompt.isEmpty() || cleanReply.isEmpty()) return
        _state.update {
            it.copy(
                messages = it.messages +
                    GeminiMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = true,
                        text = cleanPrompt,
                    ) +
                    GeminiMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = cleanReply,
                        toolBadges = actionBadges,
                    ),
                isThinking = false,
                partialTranscript = "",
                errorMessage = null,
            )
        }
    }

    /**
     * Sends a prompt to Gemini Interactions API (`v1`) with Google Search grounding +
     * Smart Hub tool calling loop, returning the final assistant text for vocal TTS playback.
     */
    suspend fun askGemini(
        prompt: String,
        toolExecutor: SmartHubToolExecutor,
    ): String? {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return null

        val cfg = configFlow.first()
        _state.update {
            it.copy(
                config = cfg,
                messages = it.messages + GeminiMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    text = cleaned,
                ),
                isThinking = true,
                partialTranscript = "",
                errorMessage = null,
            )
        }

        if (cfg.apiKey.isBlank()) {
            val fallbackMsg = "Add your Gemini API key in Smart Hub Settings to enable live answers, news, and voice feedback."
            _state.update {
                it.copy(
                    isThinking = false,
                    errorMessage = fallbackMsg,
                )
            }
            return null
        }

        val result = withContext(Dispatchers.IO) {
            runCatching {
                runInteractionLoop(
                    apiKey = cfg.apiKey,
                    modelId = cfg.model.modelId,
                    enableGoogleSearch = cfg.enableGoogleSearch,
                    initialPrompt = cleaned,
                    toolExecutor = toolExecutor,
                )
            }
        }

        return result.fold(
            onSuccess = { reply ->
                _state.update {
                    it.copy(
                        isThinking = false,
                        messages = it.messages + reply,
                        errorMessage = null,
                    )
                }
                reply.text
            },
            onFailure = { err ->
                val message = err.message ?: "Gemini request failed"
                _state.update {
                    it.copy(
                        isThinking = false,
                        errorMessage = message,
                    )
                }
                null
            },
        )
    }

    private suspend fun runInteractionLoop(
        apiKey: String,
        modelId: String,
        enableGoogleSearch: Boolean,
        initialPrompt: String,
        toolExecutor: SmartHubToolExecutor,
    ): GeminiMessage {
        val toolsArray = GeminiProtocol.buildToolsJson(enableGoogleSearch)
        val nowLocalIso = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val systemPrompt = "You are the Smart Hub voice assistant on a Lenovo Tab Plus smart display. " +
            "Current local date and time: $nowLocalIso. " +
            "Give clear, helpful, concise answers ideal for both quick reading on a tablet screen and being read aloud. " +
            "For simple factual or kitchen conversion questions (e.g. teaspoons in a cup), state the direct answer immediately in 1-2 short sentences. " +
            "For news, weather outside the local city, sports, or current events, use Google Search grounding and summarize top points cleanly. " +
            "Use the provided tools whenever the user asks to play music, control playback/volume, set timers, toggle smart home devices, add tasks/reminders, create Google Calendar events, check Gmail inbox/unread emails, check their schedule/hub status, or open apps."

        var currentInput: Any = initialPrompt
        var currentPrevId: String? = previousInteractionId
        val executedBadges = mutableListOf<String>()
        var lastResponseJson = JSONObject()

        // Allow up to 4 tool-call hops per user turn
        for (hop in 0 until 4) {
            val payload = JSONObject().apply {
                put("model", modelId)
                put("input", currentInput)
                put("system_instruction", systemPrompt)
                put("tools", toolsArray)
                if (!currentPrevId.isNullOrBlank()) {
                    put("previous_interaction_id", currentPrevId)
                }
            }

            lastResponseJson = postInteraction(apiKey, payload)
            val interactionId = lastResponseJson.optString("id").takeIf { it.isNotBlank() }
            if (interactionId != null) {
                currentPrevId = interactionId
                previousInteractionId = interactionId
            }

            val steps = lastResponseJson.optJSONArray("steps") ?: JSONArray()
            val functionResults = JSONArray()

            for (i in 0 until steps.length()) {
                val step = steps.optJSONObject(i) ?: continue
                if (step.optString("type") == "function_call") {
                    val callId = step.optString("id")
                    val fnName = step.optString("name")
                    val fnArgs = step.optJSONObject("arguments") ?: JSONObject()

                    val (toolOutputJson, badge) = toolExecutor.executeTool(fnName, fnArgs)
                    if (badge.isNotBlank()) executedBadges.add(badge)

                    functionResults.put(
                        JSONObject()
                            .put("type", "function_result")
                            .put("name", fnName)
                            .put("call_id", callId)
                            .put(
                                "result",
                                JSONArray().put(
                                    JSONObject()
                                        .put("type", "text")
                                        .put("text", toolOutputJson),
                                ),
                            ),
                    )
                }
            }

            if (functionResults.length() == 0) {
                break
            }
            currentInput = functionResults
        }

        val (text, citations) = extractOutputTextAndCitations(lastResponseJson)
        val finalText = text.ifBlank {
            if (executedBadges.isNotEmpty()) executedBadges.joinToString(" · ")
            else "Done."
        }

        return GeminiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = finalText,
            toolBadges = executedBadges.distinct(),
            citations = citations.distinctBy { it.url }.take(4),
        )
    }

    private fun extractOutputTextAndCitations(root: JSONObject): Pair<String, List<GeminiCitation>> {
        val steps = root.optJSONArray("steps") ?: return "" to emptyList()
        val textParts = mutableListOf<String>()
        val citations = mutableListOf<GeminiCitation>()

        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") != "model_output") continue
            val content = step.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val block = content.optJSONObject(j) ?: continue
                if (block.optString("type") == "text") {
                    val t = block.optString("text").trim()
                    if (t.isNotEmpty()) textParts.add(t)

                    val annotations = block.optJSONArray("annotations")
                    if (annotations != null) {
                        for (k in 0 until annotations.length()) {
                            val ann = annotations.optJSONObject(k) ?: continue
                            if (ann.optString("type") == "url_citation") {
                                val url = ann.optString("url").trim()
                                val title = ann.optString("title").trim().ifEmpty { url }
                                if (url.isNotEmpty()) {
                                    citations.add(GeminiCitation(title = title, url = url))
                                }
                            }
                        }
                    }
                }
            }
        }
        return textParts.joinToString("\n\n") to citations
    }

    private fun postInteraction(apiKey: String, body: JSONObject): JSONObject {
        val conn = (URL(GeminiProtocol.INTERACTIONS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        return try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errDetail = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP $code"
                throw IllegalStateException("Gemini API error: $errDetail")
            }
            JSONObject(raw)
        } finally {
            conn.disconnect()
        }
    }
}
