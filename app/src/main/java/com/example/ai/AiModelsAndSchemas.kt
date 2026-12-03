package com.example.ai

object ToolCostCatalog {
    const val TEXPARK_CHAT_COST = 2L
    const val TEXPARK_TRANSLATE_COST = 1L
    const val FONTS_COPY_COST = 1L
    const val FONTS_STYLE_SAVE_COST = 1L
    const val FONTS_GALLERY_SAVE_COST = 1L
    const val FONTS_CARD_EXPORT_COST = 2L
    const val SYMBOLS_COPY_COST = 1L
    const val NOTES_SAVE_COST = 1L
    const val GALLERY_SAVE_COST = 1L
}

enum class TranslatorTone(
    val label: String,
    val description: String
) {
    NATURAL("Natural", "Clear everyday phrasing"),
    FORMAL("Formal", "Polite & professional"),
    CASUAL("Casual", "Friendly & conversational"),
    CREATIVE("Creative", "Expressive & vivid"),
    TECHNICAL("Technical", "Precise terminology")
}

data class TranslatorLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val ttsTag: String?
)

val AutoDetectLanguage = TranslatorLanguage(
    code = "auto",
    name = "Auto-Detect",
    nativeName = "Auto",
    ttsTag = null
)

val SupportedTranslatorLanguages = listOf(
    TranslatorLanguage("en", "English", "English", "en-US"),
    TranslatorLanguage("es", "Spanish", "Español", "es-ES"),
    TranslatorLanguage("fr", "French", "Français", "fr-FR"),
    TranslatorLanguage("hi", "Hindi", "हिन्दी", "hi-IN"),
    TranslatorLanguage("de", "German", "Deutsch", "de-DE"),
    TranslatorLanguage("ja", "Japanese", "日本語", "ja-JP"),
    TranslatorLanguage("ko", "Korean", "한국어", "ko-KR"),
    TranslatorLanguage("zh", "Chinese (Simplified)", "简体中文", "zh-CN"),
    TranslatorLanguage("ar", "Arabic", "العربية", "ar-SA"),
    TranslatorLanguage("pt", "Portuguese", "Português", "pt-BR"),
    TranslatorLanguage("it", "Italian", "Italiano", "it-IT"),
    TranslatorLanguage("ru", "Russian", "Русский", "ru-RU"),
    TranslatorLanguage("tr", "Turkish", "Türkçe", "tr-TR"),
    TranslatorLanguage("nl", "Dutch", "Nederlands", "nl-NL"),
    TranslatorLanguage("pl", "Polish", "Polski", "pl-PL"),
    TranslatorLanguage("vi", "Vietnamese", "Tiếng Việt", "vi-VN"),
    TranslatorLanguage("th", "Thai", "ไทย", "th-TH"),
    TranslatorLanguage("id", "Indonesian", "Bahasa Indonesia", "id-ID"),
    TranslatorLanguage("uk", "Ukrainian", "Українська", "uk-UA"),
    TranslatorLanguage("sv", "Swedish", "Svenska", "sv-SE"),
    TranslatorLanguage("bn", "Bengali", "বাংলা", "bn-IN"),
    TranslatorLanguage("ta", "Tamil", "தமிழ்", "ta-IN"),
    TranslatorLanguage("te", "Telugu", "తెలుగు", "te-IN"),
    TranslatorLanguage("mr", "Marathi", "मराठी", "mr-IN"),
    TranslatorLanguage("ur", "Urdu", "اردو", "ur-PK"),
    TranslatorLanguage("fa", "Persian", "فارسی", "fa-IR")
)

fun translatorLanguageByCode(code: String): TranslatorLanguage =
    if (code == AutoDetectLanguage.code) AutoDetectLanguage
    else SupportedTranslatorLanguages.firstOrNull { it.code == code } ?: SupportedTranslatorLanguages.first()

fun findTranslatorLanguageByName(name: String): TranslatorLanguage? {
    val clean = name.trim()
    if (clean.isEmpty()) return null
    return SupportedTranslatorLanguages.firstOrNull {
        it.name.equals(clean, ignoreCase = true) ||
            it.nativeName.equals(clean, ignoreCase = true) ||
            clean.contains(it.name, ignoreCase = true)
    }
}

data class TranslationSpec(
    val sourceText: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val targetTtsTag: String?,
    val tone: TranslatorTone,
    val detectedLanguage: String,
    val translatedText: String,
    val pronunciation: String,
    val alternatives: List<String>,
    val usageNote: String
)

sealed interface TranslatorUiState {
    data object Idle : TranslatorUiState
    data class Loading(val statusText: String = "Translating with Texpark...") : TranslatorUiState
    data class Ready(val spec: TranslationSpec) : TranslatorUiState
    data class Error(val message: String) : TranslatorUiState
}

// Legacy Gallery payload models retained solely so previously saved Cloud Gallery cards remain viewable.
data class AnimationScene(
    val headline: String,
    val caption: String,
    val shapeType: String,
    val motionType: String,
    val primaryHex: String,
    val accentHex: String,
    val durationMs: Int,
    val particleCount: Int
)

data class AnimationSpec(
    val title: String,
    val fps: Int,
    val bgColorHex: String,
    val scenes: List<AnimationScene>
)

data class UiLayoutSpec(
    val title: String,
    val summary: String,
    val htmlPreview: String,
    val composeSnippet: String
)

data class Primitive3D(
    val label: String,
    val shape: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val colorHex: String
)

data class Model3DSpec(
    val title: String,
    val summary: String,
    val primitives: List<Primitive3D>
)

data class InteractiveAppSpec(
    val title: String,
    val instructions: String,
    val htmlApp: String
)
