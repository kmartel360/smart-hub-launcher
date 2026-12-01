package com.smarthub.launcher.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.WakeWordProtocol
import com.smarthub.launcher.data.model.WakeWordState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.vosk.Model
import org.vosk.Recognizer
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

private val Context.wakeWordStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_wake_word")

/**
 * 100% on-device, zero-API-key custom & teachable wake-word detector backed by Vosk (`0.3.75`).
 *
 * Key design choices:
 * - Downloads the ~40 MB small English acoustic model on demand into internal storage.
 * - Uses dynamic grammar-constrained spotting (`["hey hub", "<learned alias>", "[unk]"]`)
 *   so users can customize their phrase anytime with zero hardcoding and low false triggers.
 * - Includes an interactive "Teach My Voice (Say it 3x)" mode that runs an unconstrained
 *   recognizer to learn how the Lenovo Tab Plus mic hears the user's voice in their room.
 * - Immediately stops & releases AudioRecord on detection so Android's SpeechRecognizer can
 *   capture the follow-up command cleanly with zero microphone contention.
 */
class WakeWordEngine(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("wake_word_enabled")
        val ONLY_WHEN_CHARGING = booleanPreferencesKey("wake_word_only_charging")
        val WAKE_PHRASE = stringPreferencesKey("wake_word_phrase")
        val LEARNED_ALIASES_JSON = stringPreferencesKey("wake_word_learned_aliases_json")
    }

    private val _state = MutableStateFlow(WakeWordState())
    val state: StateFlow<WakeWordState> = _state.asStateFlow()

    @Volatile
    private var voskModel: Model? = null

    private var listeningJob: Job? = null
    private var teachingJob: Job? = null
    private var onWakeDetectedCallback: (() -> Unit)? = null
    private var lastTriggerMillis: Long = 0L

    private val modelRootDir: File
        get() = File(context.filesDir, WakeWordProtocol.MODEL_DIR_NAME)

    fun setOnWakeDetectedListener(listener: () -> Unit) {
        onWakeDetectedCallback = listener
    }

    suspend fun initialize() {
        val prefs = context.wakeWordStore.data.first()
        val enabled = prefs[Keys.ENABLED] ?: false
        val onlyWhenCharging = prefs[Keys.ONLY_WHEN_CHARGING] ?: false
        val phrase = WakeWordProtocol.normalizePhrase(
            prefs[Keys.WAKE_PHRASE].orEmpty(),
        ).ifBlank { WakeWordState.DEFAULT_WAKE_PHRASE }
        val aliases = parseAliasesJson(prefs[Keys.LEARNED_ALIASES_JSON].orEmpty())
        val downloaded = findModelFolder() != null

        _state.update {
            it.copy(
                enabled = enabled && downloaded,
                onlyWhenCharging = onlyWhenCharging,
                wakePhrase = phrase,
                learnedAliases = aliases,
                isModelDownloaded = downloaded,
                statusMessage = when {
                    !downloaded -> "Tap Download & Enable (~40 MB) to turn on hands-free voice"
                    enabled -> "Ready for \"$phrase\""
                    else -> "Offline voice model ready"
                },
            )
        }
    }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun setEnabled(enabled: Boolean) {
        val downloaded = findModelFolder() != null
        val effective = enabled && downloaded
        context.wakeWordStore.edit { it[Keys.ENABLED] = effective }
        _state.update {
            it.copy(
                enabled = effective,
                isModelDownloaded = downloaded,
                errorMessage = if (enabled && !downloaded) "Download the offline voice model first" else null,
            )
        }
        if (!effective) {
            stopListening()
        }
    }

    suspend fun setOnlyWhenCharging(onlyWhenCharging: Boolean) {
        context.wakeWordStore.edit { it[Keys.ONLY_WHEN_CHARGING] = onlyWhenCharging }
        _state.update { it.copy(onlyWhenCharging = onlyWhenCharging) }
    }

    suspend fun saveWakePhrase(rawPhrase: String): Pair<Boolean, String> {
        val normalized = WakeWordProtocol.normalizePhrase(rawPhrase)
        if (normalized.length < 3) {
            return false to "Wake phrase should be at least 3 characters (e.g. \"hey hub\")"
        }
        val phraseChanged = normalized != _state.value.wakePhrase
        val aliases = if (phraseChanged) emptyList() else _state.value.learnedAliases

        context.wakeWordStore.edit { prefs ->
            prefs[Keys.WAKE_PHRASE] = normalized
            if (phraseChanged) {
                prefs[Keys.LEARNED_ALIASES_JSON] = "[]"
            }
        }
        val wasListening = _state.value.isListening
        _state.update {
            it.copy(
                wakePhrase = normalized,
                learnedAliases = aliases,
                errorMessage = null,
                statusMessage = "Wake phrase set to \"$normalized\"",
            )
        }
        if (wasListening) {
            stopListening()
            startListening()
        }
        return true to "Wake phrase set to \"$normalized\""
    }

    suspend fun clearLearnedAliases() {
        context.wakeWordStore.edit { it[Keys.LEARNED_ALIASES_JSON] = "[]" }
        val wasListening = _state.value.isListening
        _state.update {
            it.copy(
                learnedAliases = emptyList(),
                statusMessage = "Cleared learned voice variants",
            )
        }
        if (wasListening) {
            stopListening()
            startListening()
        }
    }

    /**
     * Downloads and extracts the ~40 MB Vosk small English acoustic model once into internal filesDir.
     */
    suspend fun downloadOfflineModel(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (_state.value.isDownloadingModel) {
            return@withContext false to "Model download already in progress"
        }
        stopListening()
        cancelTeaching()

        _state.update {
            it.copy(
                isDownloadingModel = true,
                modelDownloadProgress = 0f,
                errorMessage = null,
                statusMessage = "Downloading offline voice model (~40 MB)...",
            )
        }

        val zipFile = File(context.cacheDir, "vosk-small-en.zip")
        val targetRoot = modelRootDir

        val result = runCatching {
            val conn = (URL(WakeWordProtocol.MODEL_ZIP_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("Model download failed (HTTP $code)")
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: 41_200_000L
            var downloaded = 0L
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(zipFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var lastReport = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 140L) {
                            lastReport = now
                            val frac = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.85f)
                            _state.update { it.copy(modelDownloadProgress = frac) }
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            _state.update {
                it.copy(
                    modelDownloadProgress = 0.90f,
                    statusMessage = "Extracting offline voice model...",
                )
            }

            if (targetRoot.exists()) targetRoot.deleteRecursively()
            targetRoot.mkdirs()
            val canonicalRoot = targetRoot.canonicalPath + File.separator

            ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val outFile = File(targetRoot, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                        throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val r = zis.read(buf)
                                if (r <= 0) break
                                fos.write(buf, 0, r)
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            zipFile.delete()
            val resolved = findModelFolder()
                ?: throw IllegalStateException("Extracted model folder missing expected Vosk files")
            resolved
        }

        result.fold(
            onSuccess = {
                // Auto-enable immediately once downloaded for effortless 1-tap setup
                context.wakeWordStore.edit { it[Keys.ENABLED] = true }
                _state.update {
                    it.copy(
                        enabled = true,
                        isModelDownloaded = true,
                        isDownloadingModel = false,
                        modelDownloadProgress = 1f,
                        errorMessage = null,
                        statusMessage = "Voice model ready — listening for \"${it.wakePhrase}\"",
                    )
                }
                true to "Offline voice model installed and enabled"
            },
            onFailure = { err ->
                zipFile.delete()
                val msg = err.message ?: "Unable to download offline voice model"
                _state.update {
                    it.copy(
                        isDownloadingModel = false,
                        modelDownloadProgress = 0f,
                        errorMessage = msg,
                        statusMessage = null,
                    )
                }
                false to msg
            },
        )
    }

    /**
     * Starts continuous, silent, grammar-constrained on-device wake-word detection.
     */
    fun startListening() {
        val current = _state.value
        if (!current.enabled || !current.isModelDownloaded || current.isTeaching || !hasAudioPermission()) {
            return
        }
        if (listeningJob?.isActive == true) return

        val phrase = current.wakePhrase
        val aliases = current.learnedAliases

        listeningJob = scope.launch(Dispatchers.IO) {
            val model = ensureModelLoaded() ?: return@launch
            val grammar = WakeWordProtocol.buildVoskGrammarJson(phrase, aliases)
            var recognizer: Recognizer? = null
            var recorder: AudioRecord? = null

            try {
                val activeRecognizer = Recognizer(model, SAMPLE_RATE.toFloat(), grammar)
                recognizer = activeRecognizer
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                val activeRecorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2,
                )
                recorder = activeRecorder
                if (activeRecorder.state != AudioRecord.STATE_INITIALIZED) {
                    _state.update { it.copy(isListening = false, errorMessage = "Unable to open microphone for wake word") }
                    return@launch
                }

                activeRecorder.startRecording()
                _state.update {
                    it.copy(
                        isListening = true,
                        errorMessage = null,
                        statusMessage = "Listening for \"$phrase\"...",
                    )
                }

                val buffer = ShortArray(2048)
                var lastMeterMillis = 0L
                while (isActive) {
                    val read = activeRecorder.read(buffer, 0, buffer.size)
                    if (read <= 0) {
                        delay(20L)
                        continue
                    }

                    // Update live Mic Level Meter ~8x/sec so user can confirm room pickup in Settings
                    val nowMeter = System.currentTimeMillis()
                    if (nowMeter - lastMeterMillis >= 120L) {
                        lastMeterMillis = nowMeter
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSq += s * s
                        }
                        val rms = kotlin.math.sqrt(sumSq / read)
                        val normalizedLevel = ((rms / 6500.0).toFloat()).coerceIn(0f, 1f)
                        _state.update { it.copy(micLevel = normalizedLevel) }
                    }

                    val isFinal = activeRecognizer.acceptWaveForm(buffer, read)
                    val json = if (isFinal) activeRecognizer.result else activeRecognizer.partialResult

                    if (WakeWordProtocol.matchesWakeWord(json, phrase, aliases)) {
                        val now = System.currentTimeMillis()
                        if (now - lastTriggerMillis >= TRIGGER_COOLDOWN_MS) {
                            lastTriggerMillis = now
                            // Release mic BEFORE invoking follow-up SpeechRecognizer
                            runCatching { activeRecorder.stop() }
                            runCatching { activeRecorder.release() }
                            recorder = null
                            runCatching { activeRecognizer.close() }
                            recognizer = null

                            _state.update {
                                it.copy(
                                    isListening = false,
                                    micLevel = 0f,
                                    lastTriggeredAtMillis = now,
                                    statusMessage = "Heard \"$phrase\"!",
                                )
                            }
                            playWakeChime()
                            // Give Android Audio HAL 150ms to release the mic cleanly before SpeechRecognizer opens it
                            delay(150L)
                            withContext(Dispatchers.Main) {
                                onWakeDetectedCallback?.invoke()
                            }
                            return@launch
                        }
                    }
                }
            } catch (err: Exception) {
                if (isActive) {
                    _state.update {
                        it.copy(
                            isListening = false,
                            micLevel = 0f,
                            errorMessage = err.message ?: "Wake word listener stopped",
                        )
                    }
                }
            } finally {
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                runCatching { recognizer?.close() }
                _state.update { it.copy(isListening = false, micLevel = 0f) }
            }
        }
    }

    fun stopListening(statusHint: String? = null) {
        listeningJob?.cancel()
        listeningJob = null
        _state.update {
            it.copy(
                isListening = false,
                micLevel = 0f,
                statusMessage = statusHint ?: it.statusMessage,
            )
        }
    }

    /**
     * Interactive "Teach My Voice (Say it 3x)" mode:
     * Uses Vosk's full vocabulary recognizer to capture how your room mic hears your voice
     * saying your chosen phrase 3 times, then stores any phonetic variants as learned aliases.
     */
    fun startTeachingWakeWord(onComplete: (String) -> Unit) {
        if (!_state.value.isModelDownloaded || !hasAudioPermission()) {
            onComplete("Download the offline voice model and allow Microphone first")
            return
        }
        stopListening()
        teachingJob?.cancel()

        val phrase = _state.value.wakePhrase
        _state.update {
            it.copy(
                isTeaching = true,
                teachStep = 1,
                teachHeardSamples = emptyList(),
                errorMessage = null,
                statusMessage = "Sample 1 of ${WakeWordState.TEACH_SAMPLE_TARGET}: Say \"$phrase\" now...",
            )
        }

        teachingJob = scope.launch(Dispatchers.IO) {
            val model = ensureModelLoaded() ?: run {
                _state.update { it.copy(isTeaching = false, errorMessage = "Unable to load voice model") }
                return@launch
            }
            var recognizer: Recognizer? = null
            var recorder: AudioRecord? = null
            val collected = mutableListOf<String>()

            try {
                recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2,
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    _state.update { it.copy(isTeaching = false, errorMessage = "Unable to open microphone") }
                    return@launch
                }

                recorder.startRecording()
                val buffer = ShortArray(2048)
                val deadlineMillis = System.currentTimeMillis() + 35_000L

                while (isActive && collected.size < WakeWordState.TEACH_SAMPLE_TARGET && System.currentTimeMillis() < deadlineMillis) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) {
                        delay(20L)
                        continue
                    }
                    if (recognizer.acceptWaveForm(buffer, read)) {
                        val heard = WakeWordProtocol.extractTranscript(recognizer.result)
                        if (heard.length >= 2) {
                            collected.add(heard)
                            playWakeChime()
                            val nextStep = (collected.size + 1).coerceAtMost(WakeWordState.TEACH_SAMPLE_TARGET)
                            _state.update {
                                it.copy(
                                    teachStep = nextStep,
                                    teachHeardSamples = collected.toList(),
                                    statusMessage = if (collected.size < WakeWordState.TEACH_SAMPLE_TARGET) {
                                        "Heard \"$heard\" — Sample $nextStep of ${WakeWordState.TEACH_SAMPLE_TARGET}: Say \"$phrase\" again..."
                                    } else {
                                        "Learned your voice for \"$phrase\"!"
                                    },
                                )
                            }
                        }
                    }
                }

                val aliases = WakeWordProtocol.extractLearnedAliases(phrase, collected)
                context.wakeWordStore.edit { prefs ->
                    val arr = JSONArray()
                    aliases.forEach { arr.put(it) }
                    prefs[Keys.LEARNED_ALIASES_JSON] = arr.toString()
                }

                val summary = if (collected.isEmpty()) {
                    "Didn't hear any speech — move closer and try Teach again"
                } else if (aliases.isEmpty()) {
                    "Great match! Your voice matched \"$phrase\" cleanly (${collected.size} samples)."
                } else {
                    "Learned ${aliases.size} voice variant${if (aliases.size == 1) "" else "s"} for \"$phrase\"."
                }

                _state.update {
                    it.copy(
                        isTeaching = false,
                        teachStep = 0,
                        learnedAliases = aliases,
                        statusMessage = summary,
                    )
                }
                withContext(Dispatchers.Main) { onComplete(summary) }
            } catch (err: Exception) {
                if (isActive) {
                    val msg = err.message ?: "Teaching interrupted"
                    _state.update { it.copy(isTeaching = false, teachStep = 0, errorMessage = msg) }
                    withContext(Dispatchers.Main) { onComplete(msg) }
                }
            } finally {
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                runCatching { recognizer?.close() }
            }
        }
    }

    fun cancelTeaching() {
        teachingJob?.cancel()
        teachingJob = null
        if (_state.value.isTeaching) {
            _state.update {
                it.copy(
                    isTeaching = false,
                    teachStep = 0,
                    statusMessage = "Wake word teaching cancelled",
                )
            }
        }
    }

    private fun ensureModelLoaded(): Model? {
        voskModel?.let { return it }
        val dir = findModelFolder() ?: return null
        return runCatching {
            Model(dir.absolutePath).also { voskModel = it }
        }.onFailure { err ->
            _state.update { it.copy(errorMessage = "Failed to load voice model: ${err.message}") }
        }.getOrNull()
    }

    private fun findModelFolder(): File? {
        val root = modelRootDir
        if (!root.exists()) return null
        if (File(root, "am").exists() || File(root, "conf").exists()) return root
        return root.listFiles()?.firstOrNull { child ->
            child.isDirectory && (File(child, "am").exists() || File(child, "conf").exists())
        }
    }

    private fun playWakeChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 160)
            scope.launch {
                delay(240L)
                runCatching { tone.release() }
            }
        }
    }

    private fun parseAliasesJson(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val TRIGGER_COOLDOWN_MS = 3_000L
    }
}
