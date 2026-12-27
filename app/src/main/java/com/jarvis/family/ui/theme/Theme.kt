package com.jarvis.family.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jarvis.family.domain.model.AccentStyle
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.ThemeMode

data class JarvisPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val glow: Color,
    val accent: Color,
    val fridayAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean
) {
    fun forAssistant(assistant: AssistantId): Color =
        if (assistant == AssistantId.FRIDAY) fridayAccent else accent
}

val LocalJarvisPalette = staticCompositionLocalOf {
    JarvisPalette(
        Color(0xFF040A18), Color(0xFF0A1730), Color(0xFF102244),
        Color(0xFF1B3A63), Color(0xFF00E5FF), Color(0xFF00E5FF),
        Color(0xFFB388FF), Color(0xFFEAF6FF), Color(0xFF9AB4D0),
        Color(0xFF22D3A6), Color(0xFFFBBF24), Color(0xFFF87171), true
    )
}

fun paletteFor(accentStyle: AccentStyle, dark: Boolean): JarvisPalette {
    val primary = when (accentStyle) {
        AccentStyle.CYAN -> Color(0xFF00E5FF)
        AccentStyle.ELECTRIC_BLUE -> Color(0xFF3B82F6)
        AccentStyle.VIOLET -> Color(0xFFA78BFA)
        AccentStyle.AMBER -> Color(0xFFF59E0B)
    }
    return if (dark) JarvisPalette(
        background = Color(0xFF040A18),
        surface = Color(0xFF0A1730),
        surfaceElevated = Color(0xFF102244),
        border = Color(0xFF1E3E6A),
        glow = primary,
        accent = primary,
        fridayAccent = if (accentStyle == AccentStyle.VIOLET) Color(0xFF38BDF8) else Color(0xFFB388FF),
        textPrimary = Color(0xFFEAF6FF),
        textSecondary = Color(0xFF9AB4D0),
        success = Color(0xFF22D3A6),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171),
        isDark = true
    ) else JarvisPalette(
        background = Color(0xFFF2F6FC),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFE7EEF9),
        border = Color(0xFFC7D7EC),
        glow = primary,
        accent = if (accentStyle == AccentStyle.AMBER) Color(0xFFB45309) else primary.copy(alpha = 0.85f),
        fridayAccent = Color(0xFF7C3AED),
        textPrimary = Color(0xFF0B1D38),
        textSecondary = Color(0xFF4C6584),
        success = Color(0xFF0F9D75),
        warning = Color(0xFFB45309),
        danger = Color(0xFFDC2626),
        isDark = false
    )
}

@Composable
fun JarvisTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentStyle: AccentStyle = AccentStyle.CYAN,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = paletteFor(accentStyle, dark)
    val scheme = if (dark) darkColorScheme(
        primary = palette.accent,
        onPrimary = Color(0xFF03101F),
        secondary = palette.fridayAccent,
        background = palette.background,
        surface = palette.surface,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        error = palette.danger
    ) else lightColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        secondary = palette.fridayAccent,
        background = palette.background,
        surface = palette.surface,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary,
        error = palette.danger
    )
    CompositionLocalProvider(LocalJarvisPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
