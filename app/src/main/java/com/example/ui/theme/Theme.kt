package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private fun buildStudioDarkScheme(accent: StudioThemeAccent): ColorScheme = darkColorScheme(
    primary = accent.primaryDark,
    onPrimary = Color(0xFF0A1026),
    primaryContainer = accent.primaryDark.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = accent.secondaryDark,
    onSecondary = Color(0xFF002B36),
    secondaryContainer = accent.secondaryDark.copy(alpha = 0.20f),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = accent.tertiaryDark,
    onTertiary = Color(0xFF2A0B52),
    tertiaryContainer = accent.tertiaryDark.copy(alpha = 0.20f),
    onTertiaryContainer = Color(0xFFF3E8FF),
    background = MidnightBg,
    onBackground = DarkOnBg,
    surface = MidnightSurface,
    onSurface = DarkOnBg,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF1F2752),
    error = ErrorCoral,
    onError = Color.White
)

private fun buildStudioLightScheme(accent: StudioThemeAccent): ColorScheme = lightColorScheme(
    primary = accent.primaryLight,
    onPrimary = Color.White,
    primaryContainer = accent.primaryLight.copy(alpha = 0.14f),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = accent.secondaryLight,
    onSecondary = Color.White,
    secondaryContainer = accent.secondaryLight.copy(alpha = 0.16f),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = accent.tertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = accent.tertiaryLight.copy(alpha = 0.14f),
    onTertiaryContainer = Color(0xFF2E1065),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = ErrorCoral,
    onError = Color.White
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TexparkStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentKey: String = "indigo_cyan",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val accent = themeAccentByKey(accentKey)
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildStudioDarkScheme(accent)
        else -> buildStudioLightScheme(accent)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
