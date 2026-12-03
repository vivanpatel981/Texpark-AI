package com.example.media

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class SpeechPlayerState(
    val ready: Boolean = false,
    val speaking: Boolean = false,
    val error: String? = null
)

class SpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(SpeechPlayerState())
    val state: StateFlow<SpeechPlayerState> = _state.asStateFlow()

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var initializing = false

    fun ensureInitialized() {
        if (tts != null || initializing) return
        synchronized(this) {
            if (tts != null || initializing) return
            initializing = true
            val engine = TextToSpeech(appContext) { status ->
                initializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale.US)
                    val unsupported = res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED
                    _state.update {
                        it.copy(
                            ready = true,
                            speaking = false,
                            error = if (unsupported) "Default English voice pack unavailable on device." else null
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            ready = false,
                            speaking = false,
                            error = "Device Text-to-Speech engine unavailable."
                        )
                    }
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.update { it.copy(speaking = true, error = null) }
                }

                override fun onDone(utteranceId: String?) {
                    _state.update { it.copy(speaking = false) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.update { it.copy(speaking = false, error = "Playback error occurred.") }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _state.update { it.copy(speaking = false, error = "Playback error occurred.") }
                }
            })
            tts = engine
        }
    }

    fun speak(
        text: String,
        languageTag: String? = null,
        pitch: Float = 1.0f,
        rate: Float = 1.0f
    ) {
        ensureInitialized()
        val engine = tts ?: return
        if (!_state.value.ready || text.isBlank()) return
        var warning: String? = null
        if (!languageTag.isNullOrBlank()) {
            val targetLocale = Locale.forLanguageTag(languageTag)
            val res = engine.setLanguage(targetLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
                warning = "Device voice pack for ${targetLocale.displayLanguage} is not installed; using default voice."
            }
        } else {
            engine.setLanguage(Locale.US)
        }
        engine.setPitch(pitch.coerceIn(0.5f, 1.8f))
        engine.setSpeechRate(rate.coerceIn(0.5f, 1.8f))
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        _state.update { it.copy(speaking = true, error = warning) }
    }

    fun stop() {
        tts?.stop()
        _state.update { it.copy(speaking = false) }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
