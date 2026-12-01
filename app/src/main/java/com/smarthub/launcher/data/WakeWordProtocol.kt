package com.smarthub.launcher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin wake-word normalization, Vosk dynamic grammar generation,
 * phonetic alias learning, and match detection.
 */
object WakeWordProtocol {
    const val MODEL_ZIP_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    const val MODEL_DIR_NAME = "vosk-model-en"

    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s']+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun normalizePhrase(raw: String): String {
        return raw.lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    /**
     * Builds a tight Vosk JSON grammar list containing the canonical wake phrase,
     * any learned voice aliases, and "[unk]" so unrelated speech/TV audio is rejected.
     */
    fun buildVoskGrammarJson(
        wakePhrase: String,
        learnedAliases: List<String>,
    ): String {
        val canonical = normalizePhrase(wakePhrase).ifBlank { "hey hub" }
        val entries = linkedSetOf(canonical)
        learnedAliases.forEach { alias ->
            val norm = normalizePhrase(alias)
            if (norm.length >= 3 && norm != "[unk]") {
                entries.add(norm)
            }
        }
        entries.add("[unk]")
        val arr = JSONArray()
        entries.forEach { arr.put(it) }
        return arr.toString()
    }

    /**
     * Checks whether a Vosk partial or final JSON payload contains the wake phrase or a learned alias.
     */
    fun matchesWakeWord(
        voskJson: String,
        wakePhrase: String,
        learnedAliases: List<String>,
    ): Boolean {
        val heard = extractTranscript(voskJson)
        if (heard.isEmpty()) return false

        val targets = buildSet {
            val canonical = normalizePhrase(wakePhrase)
            if (canonical.isNotEmpty()) add(canonical)
            learnedAliases.map(::normalizePhrase).filter { it.length >= 3 }.forEach { add(it) }
        }
        if (targets.isEmpty()) return false

        return targets.any { target ->
            heard == target ||
                heard.startsWith("$target ") ||
                heard.endsWith(" $target") ||
                heard.contains(" $target ")
        }
    }

    fun extractTranscript(voskJson: String): String {
        if (voskJson.isBlank()) return ""
        val obj = runCatching { JSONObject(voskJson) }.getOrNull() ?: return ""
        val raw = obj.optString("text").ifBlank { obj.optString("partial") }
        val cleaned = raw.replace("[unk]", " ")
        return normalizePhrase(cleaned)
    }

    /**
     * Given the user's 3 spoken samples during "Teach Wake Word", extracts clean phonetic aliases
     * (different from the canonical phrase, reasonable length, max 5) so the recognizer adapts
     * to the user's voice and room acoustics.
     */
    fun extractLearnedAliases(
        wakePhrase: String,
        heardSamples: List<String>,
    ): List<String> {
        val canonical = normalizePhrase(wakePhrase)
        val canonicalWords = canonical.split(" ").filter { it.isNotBlank() }.size.coerceAtLeast(1)
        val aliases = linkedSetOf<String>()

        heardSamples.forEach { sample ->
            val norm = normalizePhrase(sample)
            if (norm.length >= 3 && norm != canonical) {
                val words = norm.split(" ").filter { it.isNotBlank() }
                // Only keep compact utterances close in length to the target phrase
                if (words.size in 1..(canonicalWords + 2)) {
                    aliases.add(norm)
                }
            }
        }
        return aliases.take(5)
    }
}
