package com.example.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.LyricLine
import com.example.model.LyricsLanguageOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private const val TAG = "GeminiLyricsService"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 38_000L
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024 // keep safely under 20MB inline limit

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class DecodedLyricsResult(
    val lines: List<LyricLine>,
    val sourceLabel: String,
)

/**
 * Decodes sung song audio into line-by-line synced lyrics using Firebase AI Logic (Gemini).
 * Zero API key needed; handles transient quota/timeout errors gracefully with fallback model
 * and actionable errors so the user can also use local .lrc/.srt import or Tap-to-Sync.
 */
class GeminiLyricsService(private val context: Context) {

    private val lyricsSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "One sung lyric line, concise and singable"),
                        "startMs" to Schema.integer(description = "Start timestamp in milliseconds"),
                        "endMs" to Schema.integer(description = "End timestamp in milliseconds"),
                    ),
                ),
                description = "Ordered line-by-line synced lyrics spanning the song duration",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lyricsSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary lyrics model timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary lyrics model hit transient failure; trying fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun decodeSongLyrics(
        audioUriString: String?,
        audioMimeFallback: String?,
        totalDurationMs: Long,
        language: LyricsLanguageOption,
        hintText: String = "",
    ): DecodedLyricsResult = withContext(Dispatchers.IO) {
        val safeDuration = totalDurationMs.coerceIn(2000L, 600_000L)
        val inlineMedia = if (!audioUriString.isNullOrBlank()) {
            readInlineMedia(Uri.parse(audioUriString), audioMimeFallback)
        } else null

        if (inlineMedia == null && hintText.isBlank()) {
            throw IllegalStateException(
                "Add a song file (under 18 MB) on the Music tab first, or paste lyrics / import .lrc / .srt for offline sync.",
            )
        }

        val sourceLabel = if (inlineMedia != null) "Song audio decoded" else "Lyrics auto-timed"

        val prompt = buildString {
            appendLine("You are an expert lyrical music video transcription and timing engine.")
            appendLine(language.directive)
            appendLine("The song/timeline duration is $safeDuration milliseconds.")
            appendLine("Return concise, poetic, singable line-by-line lyrics (`text`, `startMs`, `endMs`) strictly within 0..$safeDuration ms.")
            appendLine("Lines must be monotonically ordered, non-overlapping, typically 3-8 words per line lasting 1800-5000ms.")
            if (inlineMedia != null) {
                appendLine("Listen carefully to the vocals in the attached audio and transcribe every sung line accurately with matching startMs and endMs.")
                if (hintText.isNotBlank()) {
                    appendLine("Helpful spelling/title reference from user:\n${hintText.trim()}")
                }
            } else {
                appendLine("Align these provided lyrics into natural musical timing across 0..$safeDuration ms:")
                appendLine(hintText.trim())
            }
        }

        val request: Content = content {
            if (inlineMedia != null) {
                inlineData(inlineMedia.bytes, inlineMedia.mimeType)
            }
            text(prompt)
        }

        val rawJson = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(request).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("No response received. Try importing an .lrc/.srt file or using Tap to Sync.")
        }

        val lines = parseLyricLines(rawJson, safeDuration)
        if (lines.isEmpty()) {
            throw IllegalStateException("Could not detect sung lyrics. Try Paste or Tap to Sync for offline alignment.")
        }
        DecodedLyricsResult(lines = lines, sourceLabel = sourceLabel)
    }

    private fun parseLyricLines(jsonString: String, maxDurationMs: Long): List<LyricLine> {
        val root = JSONObject(jsonString)
        val array = root.optJSONArray("lines") ?: return emptyList()
        val parsed = mutableListOf<LyricLine>()
        var cursorMs = 0L
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val text = obj.optString("text").trim()
            if (text.isEmpty()) continue
            val start = obj.optLong("startMs", cursorMs).coerceIn(cursorMs, maxDurationMs)
            if (start >= maxDurationMs) break
            val end = obj.optLong("endMs", start + 2600L)
                .coerceIn(start + 450L, maxDurationMs.coerceAtLeast(start + 450L))
                .coerceAtMost(maxDurationMs)
            parsed.add(LyricLine(text = text, startMs = start, endMs = end))
            cursorMs = end
        }
        return parsed
    }

    private data class InlineAudio(val bytes: ByteArray, val mimeType: String)

    private fun readInlineMedia(uri: Uri, fallbackMime: String?): InlineAudio? {
        return try {
            val mime = context.contentResolver.getType(uri)
                ?.takeIf { it.startsWith("audio/") || it.startsWith("video/") }
                ?: fallbackMime
                ?: "audio/mpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INLINE_AUDIO_BYTES) {
                        Log.w(TAG, "Audio exceeds 18MB inline limit")
                        return null
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return null
            if (bytes.isEmpty()) null else InlineAudio(bytes, mime)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read audio bytes for lyrics decode", e)
            null
        }
    }
}
