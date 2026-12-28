package com.example.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.CaptionLanguageOption
import com.example.model.CaptionWord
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

private const val TAG = "GeminiCaptionService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_MEDIA_BYTES = 18 * 1024 * 1024 // < 20 MB limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class GeneratedCaptionsResult(
    val words: List<CaptionWord>,
    val sourceLabel: String,
)

/**
 * Generates word-level timed kinetic captions using Firebase AI Logic (Gemini).
 * Supports real multimodal audio/video transcription (< 18 MB inline payload) as well
 * as script-to-kinetic-timestamp alignment when no device audio/video file is attached.
 */
class GeminiCaptionService(private val context: Context) {

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Single spoken word or short punctuation-attached word"),
                        "startMs" to Schema.integer(description = "Word start timestamp in milliseconds on the timeline"),
                        "endMs" to Schema.integer(description = "Word end timestamp in milliseconds on the timeline"),
                    ),
                ),
                description = "Ordered list of word-level timestamps spanning the clip duration",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionsSchema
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

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary caption model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary caption model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateWordLevelCaptions(
        mediaUriString: String?,
        mediaMimeFallback: String?,
        totalDurationMs: Long,
        language: CaptionLanguageOption,
        scriptOrPrompt: String,
    ): GeneratedCaptionsResult = withContext(Dispatchers.IO) {
        val safeDuration = totalDurationMs.coerceIn(1000L, 120_000L)
        val inlinePayload = if (!mediaUriString.isNullOrBlank()) {
            readInlineMedia(Uri.parse(mediaUriString), mediaMimeFallback)
        } else null

        val sourceLabel = when {
            inlinePayload != null -> "Audio/Video transcription"
            scriptOrPrompt.isNotBlank() -> "Script alignment"
            else -> "AI timed captions"
        }

        val promptText = buildString {
            appendLine("You are a precision kinetic video caption engine for short-form Reels/Shorts.")
            appendLine(language.promptDirective)
            appendLine("The video timeline duration is exactly $safeDuration milliseconds.")
            appendLine("Produce word-level timestamps (`text`, `startMs`, `endMs`) strictly within 0..$safeDuration ms.")
            appendLine("Each entry must be a SINGLE word (no multi-word sentences), monotonically increasing, non-overlapping, with natural speaking cadence (~180-480ms per word).")
            if (inlinePayload != null) {
                appendLine("Transcribe the actual speech in the attached media carefully with accurate word startMs and endMs.")
                if (scriptOrPrompt.isNotBlank()) {
                    appendLine("Speaker/context notes to help spelling accuracy: ${scriptOrPrompt.trim()}")
                }
            } else if (scriptOrPrompt.isNotBlank()) {
                appendLine("Align this exact script into energetic word-level timestamps across 0..$safeDuration ms:")
                appendLine("\"${scriptOrPrompt.trim()}\"")
            } else {
                appendLine("Create a concise, punchy, scroll-stopping voiceover caption script suitable for a short aesthetic reel lasting ${safeDuration / 1000.0} seconds, paced cleanly word-by-word.")
            }
        }

        val requestContent: Content = content {
            if (inlinePayload != null) {
                inlineData(inlinePayload.bytes, inlinePayload.mimeType)
            }
            text(promptText)
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty captions response.")
        }

        val words = parseCaptionWords(rawJson, safeDuration)
        if (words.isEmpty()) {
            throw IllegalStateException("No timed caption words were returned. Try adding a clearer audio clip or short script.")
        }
        GeneratedCaptionsResult(words = words, sourceLabel = sourceLabel)
    }

    private fun parseCaptionWords(jsonString: String, maxDurationMs: Long): List<CaptionWord> {
        val root = JSONObject(jsonString)
        val array = root.optJSONArray("words") ?: return emptyList()
        val parsed = mutableListOf<CaptionWord>()
        var cursorMs = 0L
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val text = obj.optString("text").trim()
            if (text.isEmpty()) continue
            val rawStart = obj.optLong("startMs", cursorMs).coerceIn(0L, maxDurationMs)
            val start = rawStart.coerceAtLeast(cursorMs)
            val rawEnd = obj.optLong("endMs", start + 280L)
            val end = rawEnd.coerceIn(start + 80L, (maxDurationMs).coerceAtLeast(start + 80L))
            if (start >= maxDurationMs) break
            parsed.add(
                CaptionWord(
                    text = text,
                    startMs = start,
                    endMs = end.coerceAtMost(maxDurationMs),
                ),
            )
            cursorMs = end.coerceAtMost(maxDurationMs)
        }
        return parsed
    }

    private data class InlineMedia(val bytes: ByteArray, val mimeType: String)

    private fun readInlineMedia(uri: Uri, fallbackMime: String?): InlineMedia? {
        return try {
            val mime = context.contentResolver.getType(uri)
                ?.takeIf { it.startsWith("audio/") || it.startsWith("video/") }
                ?: fallbackMime
                ?: return null
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INLINE_MEDIA_BYTES) {
                        Log.w(TAG, "Media exceeds 18MB inline limit; skipping binary attachment.")
                        return null
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return null
            if (bytes.isEmpty()) null else InlineMedia(bytes, mime)
        } catch (e: Exception) {
            Log.w(TAG, "Could not read media bytes for inline captioning", e)
            null
        }
    }
}
