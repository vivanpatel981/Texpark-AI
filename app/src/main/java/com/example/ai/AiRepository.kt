package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.firebase.isLikelyAppCheckError
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class TexparkBusyException(
    message: String = AiRepository.FRIENDLY_BUSY_MESSAGE,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

class AiRepository {
    companion object {
        private const val TAG = "AiRepository"
        private const val MODEL_PRIMARY = "gemini-3.8-flash"
        private const val MODEL_FALLBACK = "gemini-3.5-flash-lite"
        private const val TIMEOUT_MS = 60_000L
        private const val MAX_RETRIES = 3
        private const val INITIAL_BACKOFF_MS = 1_000L
        const val FRIENDLY_BUSY_MESSAGE =
            "Texpark AI is momentarily busy, please try again in a few seconds."
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_PRIMARY)
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_FALLBACK)
    }

    private val translationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedLanguage" to Schema.string("Detected source language name in English, e.g. English or Spanish"),
                "translatedText" to Schema.string("Natural, accurate translation into the target language matching the requested tone, with zero emojis"),
                "pronunciation" to Schema.string("Romanized or phonetic pronunciation guide in Latin characters when helpful for non-Latin scripts or learners; empty string if not needed"),
                "alternatives" to Schema.array(
                    items = Schema.string(),
                    description = "2 to 3 useful alternative phrasings in the target language"
                ),
                "usageNote" to Schema.string("1 concise practical nuance, formality, or cultural tip in English")
            )
        )
    }

    private val primaryTranslationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
            }
        )
    }

    private val fallbackTranslationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FALLBACK,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
            }
        )
    }

    private fun textModel(modelName: String) =
        if (modelName == MODEL_PRIMARY) primaryTextModel else fallbackTextModel

    private fun translationModel(modelName: String) =
        if (modelName == MODEL_PRIMARY) primaryTranslationModel else fallbackTranslationModel

    fun streamTexparkChat(
        history: List<Pair<String, String>>,
        userMessage: String,
        image: Bitmap? = null
    ): Flow<String> = flow {
        val chatHistory: List<Content> = history.takeLast(12).map { (role, text) ->
            content(role) { text(text) }
        }
        val systemHint = """
            You are Texpark AI (Texpark-7 Model), a helpful creative and productivity assistant.
            Provide clear, helpful, accurate, and well-structured answers using clean Markdown formatting when appropriate.
            Do not use emojis anywhere in your response.
        """.trimIndent()
        val effectiveUserText = userMessage.trim().ifEmpty {
            "Analyze this image and answer clearly."
        }
        val promptToSend = if (chatHistory.isEmpty()) {
            "$systemHint\n\nUser: $effectiveUserText"
        } else {
            effectiveUserText
        }

        val modelsToTry = listOf(MODEL_PRIMARY, MODEL_FALLBACK)
        var lastError: Throwable? = null
        var succeeded = false

        for (modelName in modelsToTry) {
            var attempt = 0
            while (attempt <= MAX_RETRIES) {
                val acc = StringBuilder()
                try {
                    val model = textModel(modelName)
                    val chat = model.startChat(history = chatHistory)
                    val userContent = content("user") {
                        if (image != null) {
                            image(image)
                        }
                        text(promptToSend)
                    }
                    withTimeout(TIMEOUT_MS) {
                        chat.sendMessageStream(userContent).collect { chunk ->
                            val text = chunk.text.orEmpty()
                            if (text.isNotEmpty()) {
                                acc.append(text)
                                emit(acc.toString())
                            }
                        }
                    }
                    if (acc.isBlank()) {
                        throw IllegalStateException("Empty response from model.")
                    }
                    succeeded = true
                    break
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) throw e
                    lastError = e
                    Log.w(TAG, "Timeout on $modelName (attempt ${attempt + 1})", e)
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Error on $modelName (attempt ${attempt + 1}): ${e.message}", e)
                    if (!isTransientRetryableError(e)) {
                        break
                    }
                }

                if (attempt < MAX_RETRIES) {
                    val backoffMs = INITIAL_BACKOFF_MS shl attempt
                    delay(backoffMs)
                }
                attempt++
            }
            if (succeeded) break
        }

        if (!succeeded) {
            throw toFriendlyException(lastError)
        }
    }

    suspend fun translateWithTexpark(
        text: String,
        sourceLang: TranslatorLanguage,
        targetLang: TranslatorLanguage,
        tone: TranslatorTone
    ): Result<TranslationSpec> {
        val sourceInstruction = if (sourceLang.code == AutoDetectLanguage.code) {
            "Automatically detect the source language."
        } else {
            "Source language is ${sourceLang.name} (${sourceLang.code})."
        }

        val prompt = """
            Translate the following text accurately into ${targetLang.name} (${targetLang.code}).
            $sourceInstruction
            Requested tone: ${tone.label} (${tone.description}).
            Rules:
            - Preserve meaning, formatting, and intent faithfully.
            - Do not use emojis anywhere in the translation, alternatives, or notes.
            - Provide 2 to 3 natural alternative phrasings in ${targetLang.name}.
            Text to translate:
            "$text"
        """.trimIndent()

        return runStructured(prompt) { json ->
            TranslationSpec(
                sourceText = text,
                sourceLanguage = sourceLang.name,
                targetLanguage = targetLang.name,
                targetTtsTag = targetLang.ttsTag,
                tone = tone,
                detectedLanguage = json.optString("detectedLanguage", sourceLang.name)
                    .ifBlank { sourceLang.name },
                translatedText = json.optString("translatedText", "").ifBlank {
                    throw IllegalStateException("Translation returned empty text.")
                },
                pronunciation = json.optString("pronunciation", "").trim(),
                alternatives = json.optStringList("alternatives").take(3),
                usageNote = json.optString("usageNote", "").trim()
            )
        }
    }

    private suspend fun <T> runStructured(
        prompt: String,
        parser: (JSONObject) -> T
    ): Result<T> {
        val modelsToTry = listOf(MODEL_PRIMARY, MODEL_FALLBACK)
        var lastError: Throwable? = null

        for (modelName in modelsToTry) {
            var attempt = 0
            while (attempt <= MAX_RETRIES) {
                try {
                    val model = translationModel(modelName)
                    val response = withTimeout(TIMEOUT_MS) {
                        model.generateContent(prompt)
                    }
                    val jsonText = response.text
                        ?: throw IllegalStateException("Empty structured response.")
                    val parsed = parser(JSONObject(jsonText))
                    return Result.success(parsed)
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) throw e
                    lastError = e
                    Log.w(TAG, "Structured timeout on $modelName (attempt ${attempt + 1})", e)
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Structured error on $modelName (attempt ${attempt + 1}): ${e.message}", e)
                    if (!isTransientRetryableError(e)) {
                        break
                    }
                }

                if (attempt < MAX_RETRIES) {
                    val backoffMs = INITIAL_BACKOFF_MS shl attempt
                    delay(backoffMs)
                }
                attempt++
            }
        }

        return Result.failure(toFriendlyException(lastError))
    }

    private fun isTransientRetryableError(error: Throwable): Boolean {
        val chain = generateSequence(error) { it.cause }.toList()
        if (chain.any { isLikelyAppCheckError(it.message) }) {
            return false
        }
        return chain.any { t ->
            val cls = t::class.java.simpleName.lowercase()
            val msg = t.message.orEmpty().lowercase()
            if (msg.contains("no longer available") || msg.contains("not found") || msg.contains("404")) {
                return@any false
            }
            cls.contains("serviceunavailable") ||
                cls.contains("quotaexceeded") ||
                cls.contains("timeout") ||
                cls.contains("ioexception") ||
                msg.contains("503") ||
                msg.contains("429") ||
                msg.contains("500") ||
                msg.contains("502") ||
                msg.contains("504") ||
                msg.contains("high demand") ||
                msg.contains("overloaded") ||
                msg.contains("unavailable") ||
                msg.contains("rate limit") ||
                msg.contains("ratelimit") ||
                msg.contains("resource_exhausted") ||
                msg.contains("resource exhausted") ||
                msg.contains("quota") ||
                msg.contains("too many requests") ||
                msg.contains("temporarily") ||
                msg.contains("try again") ||
                msg.contains("deadline") ||
                msg.contains("busy") ||
                msg.contains("network") ||
                msg.contains("empty")
        }
    }

    private fun toFriendlyException(error: Throwable?): Throwable {
        if (error != null) {
            val isAppCheck = generateSequence(error) { it.cause }
                .any { isLikelyAppCheckError(it.message) }
            if (isAppCheck) {
                return IllegalStateException(
                    "App Check verification is required before connecting to Texpark AI.",
                    error
                )
            }
            Log.e(TAG, "All Texpark AI attempts failed", error)
        }
        return TexparkBusyException(FRIENDLY_BUSY_MESSAGE, error)
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it, "").trim() }.filter { it.isNotBlank() }
    }
}
