package com.example.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Privacy-safe Firebase Analytics tracker for Chat and Translator engagement & performance.
 * Only logs categorical metadata, counts, and latency metrics (never raw user prompts or PII).
 */
object StudioAnalytics {
    private const val TAG = "StudioAnalytics"

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        if (analytics != null) return
        synchronized(this) {
            if (analytics == null) {
                try {
                    analytics = FirebaseAnalytics.getInstance(context.applicationContext)
                } catch (t: Throwable) {
                    Log.w(TAG, "FirebaseAnalytics initialization skipped", t)
                }
            }
        }
    }

    fun trackScreenView(screenName: String, screenClass: String) {
        logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
        }
    }

    fun trackChatPromptSubmitted(
        hasImage: Boolean,
        promptLength: Int,
        historyDepth: Int,
        isStarterPrompt: Boolean
    ) {
        logEvent("chat_message_sent") {
            putString("has_image", hasImage.toString())
            putLong("prompt_length", promptLength.toLong())
            putLong("history_depth", historyDepth.toLong())
            putString("is_starter_prompt", isStarterPrompt.toString())
        }
    }

    fun trackChatResponseCompleted(
        success: Boolean,
        latencyMs: Long,
        responseLength: Int,
        errorCategory: String? = null
    ) {
        logEvent("chat_response_completed") {
            putString("status", if (success) "success" else "error")
            putLong("latency_ms", latencyMs.coerceAtLeast(0L))
            putLong("response_length", responseLength.toLong())
            if (!errorCategory.isNullOrBlank()) {
                putString("error_category", errorCategory)
            }
        }
    }

    fun trackChatVoiceInput(action: String) {
        logEvent("chat_voice_input") {
            putString("action", action)
        }
    }

    fun trackChatImageAttached(source: String) {
        logEvent("chat_image_attached") {
            putString("source", source)
        }
    }

    fun trackChatAction(action: String) {
        logEvent("chat_engagement_action") {
            putString("action", action)
        }
    }

    fun trackTranslationSubmitted(
        sourceLanguageCode: String,
        targetLanguageCode: String,
        tone: String,
        inputLength: Int
    ) {
        logEvent("translator_submitted") {
            putString("source_language", sourceLanguageCode)
            putString("target_language", targetLanguageCode)
            putString("tone", tone)
            putLong("input_length", inputLength.toLong())
        }
    }

    fun trackTranslationCompleted(
        success: Boolean,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        detectedLanguage: String? = null,
        tone: String,
        latencyMs: Long,
        outputLength: Int = 0,
        errorCategory: String? = null
    ) {
        logEvent("translator_completed") {
            putString("status", if (success) "success" else "error")
            putString("source_language", sourceLanguageCode)
            putString("target_language", targetLanguageCode)
            if (!detectedLanguage.isNullOrBlank()) {
                putString("detected_language", detectedLanguage.take(40))
            }
            putString("tone", tone)
            putLong("latency_ms", latencyMs.coerceAtLeast(0L))
            putLong("output_length", outputLength.toLong())
            if (!errorCategory.isNullOrBlank()) {
                putString("error_category", errorCategory)
            }
        }
    }

    fun trackTranslatorAction(action: String, languageCode: String? = null) {
        logEvent("translator_engagement_action") {
            putString("action", action)
            if (!languageCode.isNullOrBlank()) {
                putString("language_code", languageCode)
            }
        }
    }

    private inline fun logEvent(name: String, populate: Bundle.() -> Unit) {
        val instance = analytics ?: return
        try {
            val bundle = Bundle().apply(populate)
            instance.logEvent(name, bundle)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to log event $name", t)
        }
    }
}
