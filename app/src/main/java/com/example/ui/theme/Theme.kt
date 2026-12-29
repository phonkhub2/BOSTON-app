package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentTheme(
    val label: String,
    val primary: Color,
    val containerDark: Color,
    val secondary: Color,
) {
    CRIMSON("Crimson", NeonCrimson, NeonCrimsonSoft, NeonViolet),
    VIOLET("Violet", NeonViolet, NeonVioletSoft, NeonCyan),
    CYAN("Cyan", NeonCyan, NeonCyanSoft, NeonViolet),
    LIME("Acid Lime", AcidLime, AcidLimeSoft, NeonCyan),
    AMBER("Amber", SunsetAmber, SunsetAmberSoft, NeonCrimson);

    companion object {
        fun fromRaw(raw: String?): AccentTheme =
            entries.firstOrNull { it.name == raw } ?: CRIMSON
    }
}

data class PhonkExtras(
    val glowPrimary: Color = NeonCrimson,
    val glowSecondary: Color = NeonViolet,
    val glowCyan: Color = NeonCyan,
    val isDark: Boolean = true,
)

val LocalPhonkExtras = staticCompositionLocalOf { PhonkExtras() }

val PhonkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

private fun buildDarkScheme(accent: AccentTheme): ColorScheme = darkColorScheme(
    primary = accent.primary,
    onPrimary = if (accent == AccentTheme.CYAN || accent == AccentTheme.LIME) ObsidianVoid else OnDarkPrimary,
    primaryContainer = accent.containerDark,
    onPrimaryContainer = OnDarkText,
    secondary = accent.secondary,
    onSecondary = if (accent.secondary == NeonCyan) ObsidianVoid else OnDarkPrimary,
    secondaryContainer = NeonVioletSoft,
    onSecondaryContainer = OnDarkText,
    tertiary = NeonCyan,
    onTertiary = ObsidianVoid,
    tertiaryContainer = NeonCyanSoft,
    onTertiaryContainer = OnDarkText,
    background = ObsidianVoid,
    onBackground = OnDarkText,
    surface = ObsidianBase,
    onSurface = OnDarkText,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = OnDarkMuted,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF282042),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF241C3A),
    error = DangerRed,
    onError = Color.White,
)

private fun buildLightScheme(accent: AccentTheme): ColorScheme = lightColorScheme(
    primary = accent.primary,
    onPrimary = if (accent == AccentTheme.CYAN || accent == AccentTheme.LIME) ChromeInk else Color.White,
    primaryContainer = ChromeSurfaceHigh,
    onPrimaryContainer = ChromeInk,
    secondary = accent.secondary,
    onSecondary = Color.White,
    secondaryContainer = ChromeSurface,
    onSecondaryContainer = ChromeInk,
    tertiary = Color(0xFF008B7B),
    onTertiary = Color.White,
    background = ChromeVoid,
    onBackground = ChromeInk,
    surface = ChromeBase,
    onSurface = ChromeInk,
    surfaceVariant = ChromeSurface,
    onSurfaceVariant = ChromeInkMuted,
    surfaceContainerLowest = ChromeBase,
    surfaceContainerLow = ChromeVoid,
    surfaceContainer = ChromeSurface,
    surfaceContainerHigh = ChromeSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD5CBE9),
    outline = ChromeOutline,
    outlineVariant = Color(0xFFDCD5EB),
    error = DangerRed,
    onError = Color.White,
)

@Composable
fun BostonPhonkTheme(
    darkTheme: Boolean = true,
    accentTheme: AccentTheme = AccentTheme.CRIMSON,
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) buildDarkScheme(accentTheme) else buildLightScheme(accentTheme)
    val extras = PhonkExtras(
        glowPrimary = accentTheme.primary,
        glowSecondary = accentTheme.secondary,
        glowCyan = NeonCyan,
        isDark = darkTheme,
    )
    CompositionLocalProvider(LocalPhonkExtras provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = PhonkTypography,
            shapes = PhonkShapes,
            content = content,
        )
    }
}
