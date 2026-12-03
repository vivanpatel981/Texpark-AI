package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val IndigoPrimary = Color(0xFF4F46E5)
val IndigoBright = Color(0xFF818CF8)
val IndigoDeep = Color(0xFF131740)
val IndigoSurface = Color(0xFF1A204E)
val IndigoContainerDark = Color(0xFF232B66)

val CyanAccent = Color(0xFF06B6D4)
val CyanBright = Color(0xFF22D3EE)
val CyanContainerDark = Color(0xFF0E3A4D)

val VioletPulse = Color(0xFF7C3AED)
val VioletBright = Color(0xFFC084FC)
val VioletContainerDark = Color(0xFF2E1E59)

val MidnightBg = Color(0xFF090C1E)
val MidnightSurface = Color(0xFF111632)
val MidnightSurfaceHigh = Color(0xFF1C234B)
val MidnightOutline = Color(0xFF2D376B)

val LightBg = Color(0xFFF6F8FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9EEFF)
val LightOutline = Color(0xFFCBD5E1)
val LightOnBg = Color(0xFF0F172A)
val LightOnSurfaceMuted = Color(0xFF475569)

val DarkOnBg = Color(0xFFF1F5F9)
val DarkOnSurfaceMuted = Color(0xFF94A3B8)

val SuccessMint = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)
val ErrorCoral = Color(0xFFEF4444)

data class StudioThemeAccent(
    val key: String,
    val label: String,
    val primaryDark: Color,
    val primaryLight: Color,
    val secondaryDark: Color,
    val secondaryLight: Color,
    val tertiaryDark: Color,
    val tertiaryLight: Color
)

val StudioThemeAccents = listOf(
    StudioThemeAccent(
        key = "indigo_cyan",
        label = "Indigo & Cyan",
        primaryDark = IndigoBright,
        primaryLight = IndigoPrimary,
        secondaryDark = CyanBright,
        secondaryLight = CyanAccent,
        tertiaryDark = VioletBright,
        tertiaryLight = VioletPulse
    ),
    StudioThemeAccent(
        key = "emerald_teal",
        label = "Emerald & Teal",
        primaryDark = Color(0xFF34D399),
        primaryLight = Color(0xFF059669),
        secondaryDark = Color(0xFF2DD4BF),
        secondaryLight = Color(0xFF0D9488),
        tertiaryDark = Color(0xFF38BDF8),
        tertiaryLight = Color(0xFF0284C7)
    ),
    StudioThemeAccent(
        key = "crimson_amber",
        label = "Crimson & Amber",
        primaryDark = Color(0xFFFB7185),
        primaryLight = Color(0xFFE11D48),
        secondaryDark = Color(0xFFFBBF24),
        secondaryLight = Color(0xFFD97706),
        tertiaryDark = Color(0xFFF472B6),
        tertiaryLight = Color(0xFFDB2777)
    ),
    StudioThemeAccent(
        key = "violet_magenta",
        label = "Violet & Magenta",
        primaryDark = Color(0xFFA78BFA),
        primaryLight = Color(0xFF7C3AED),
        secondaryDark = Color(0xFFF472B6),
        secondaryLight = Color(0xFFDB2777),
        tertiaryDark = CyanBright,
        tertiaryLight = CyanAccent
    ),
    StudioThemeAccent(
        key = "cobalt_sky",
        label = "Cobalt & Sky",
        primaryDark = Color(0xFF60A5FA),
        primaryLight = Color(0xFF2563EB),
        secondaryDark = Color(0xFF38BDF8),
        secondaryLight = Color(0xFF0284C7),
        tertiaryDark = Color(0xFF818CF8),
        tertiaryLight = IndigoPrimary
    ),
    StudioThemeAccent(
        key = "gold_slate",
        label = "Gold & Slate",
        primaryDark = Color(0xFFFBBF24),
        primaryLight = Color(0xFFB45309),
        secondaryDark = Color(0xFF38BDF8),
        secondaryLight = Color(0xFF0369A1),
        tertiaryDark = Color(0xFFCBD5E1),
        tertiaryLight = Color(0xFF475569)
    )
)

fun themeAccentByKey(key: String): StudioThemeAccent =
    StudioThemeAccents.firstOrNull { it.key == key } ?: StudioThemeAccents.first()

data class StudioCardPalette(
    val key: String,
    val label: String,
    val startColor: Color,
    val endColor: Color,
    val textColor: Color,
    val accentColor: Color
)

val StudioCardPalettes = listOf(
    StudioCardPalette("indigo_cyan", "Indigo Cyan", Color(0xFF131740), Color(0xFF0C3B5E), Color(0xFFF8FAFC), Color(0xFF22D3EE)),
    StudioCardPalette("electric_violet", "Electric Violet", Color(0xFF2E1065), Color(0xFF4338CA), Color(0xFFFAF5FF), Color(0xFF38BDF8)),
    StudioCardPalette("obsidian_ice", "Obsidian Ice", Color(0xFF090D16), Color(0xFF1E293B), Color(0xFFF8FAFC), Color(0xFF818CF8)),
    StudioCardPalette("aurora_teal", "Aurora Teal", Color(0xFF042F2E), Color(0xFF1E3A8A), Color(0xFFECFEFF), Color(0xFF5EEAD4)),
    StudioCardPalette("clean_paper", "Editorial Paper", Color(0xFFF8FAFC), Color(0xFFE0E7FF), Color(0xFF0F172A), Color(0xFF4F46E5)),
    StudioCardPalette("sunset_prism", "Prism Dusk", Color(0xFF3B0764), Color(0xFFBE123C), Color(0xFFFFF1F2), Color(0xFFFDE047))
)

fun paletteByKey(key: String): StudioCardPalette =
    StudioCardPalettes.firstOrNull { it.key == key } ?: StudioCardPalettes.first()
