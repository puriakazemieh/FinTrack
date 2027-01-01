package com.kazemieh.designsystem


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalAppTheme = staticCompositionLocalOf { AppTheme.PLAIN_LIGHT }

val FintrackLightScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_outlineVariant,
    onSurfaceVariant = md_theme_light_outline,
    surfaceContainer = md_theme_light_surface,
    surfaceContainerLow = md_theme_light_surface,
    surfaceContainerHigh = md_theme_light_surface,
    surfaceContainerHighest = md_theme_light_outlineVariant,
    surfaceContainerLowest = md_theme_light_background,
    surfaceTint = md_theme_light_surface,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
)

val FintrackDarkScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_outlineVariant,
    onSurfaceVariant = md_theme_dark_outline,
    surfaceContainer = md_theme_dark_surface,
    surfaceContainerLow = md_theme_dark_surface,
    surfaceContainerHigh = md_theme_dark_surface,
    surfaceContainerHighest = md_theme_dark_outlineVariant,
    surfaceContainerLowest = md_theme_dark_background,
    surfaceTint = md_theme_dark_surface,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
)

@Composable
fun FintrackTheme(
    theme: AppTheme = AppTheme.PLAIN_LIGHT,
    accent: AccentPalette = AccentPalette.Default,
    content: @Composable () -> Unit
) {
    val isLight = !theme.isDark
    val baseColorScheme = if (isLight) FintrackLightScheme else FintrackDarkScheme
    val basePalette = theme.previewColors()
    val primaryColor = if (isLight) accent.accentDeep else accent.accent
    val onPrimaryColor = if (isLight) Color.White else accent.onAccent

    val useDesignPalette = accent == AccentPalette.Default
    val colorScheme = if (useDesignPalette) baseColorScheme else baseColorScheme.copy(
        primary = primaryColor,
        onPrimary = onPrimaryColor,
        primaryContainer = if (isLight) accent.accentSoft else accent.onAccent,
        onPrimaryContainer = if (isLight) accent.accentDeep else accent.accent
    )

    val surfaceColors = if (useDesignPalette) basePalette else basePalette.copy(
        action = primaryColor,
        onAction = onPrimaryColor,
        accent = primaryColor,
        accentSoft = if (isLight) accent.accentSoft else accent.onAccent,
        accentDeep = accent.accentDeep,
        onAccent = onPrimaryColor
    )

    SystemBarsAppearance(
        darkTheme = !isLight,
        statusBarColor = colorScheme.background,
        navigationBarColor = colorScheme.background,
    )

    CompositionLocalProvider(
        LocalSpacing provides Dimensions(),
        LocalAppTheme provides theme,
        LocalFintrackColors provides surfaceColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = fintrackTypography(),
            shapes = FintrackShapes,
            content = content
        )
    }
}
