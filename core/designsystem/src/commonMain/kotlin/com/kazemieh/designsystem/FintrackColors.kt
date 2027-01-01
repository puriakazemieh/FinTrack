package com.kazemieh.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val FintrackGreen: Color @Composable get() = MaterialTheme.colorScheme.primary
val FintrackGreenDark: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
val FintrackGreenDeep: Color @Composable get() = MaterialTheme.colorScheme.primary
val FintrackGreenSoft: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
val FintrackRed: Color @Composable get() = MaterialTheme.colorScheme.error
val FintrackRedSoft: Color @Composable get() = MaterialTheme.colorScheme.errorContainer
val FintrackText2: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val FintrackText3: Color @Composable get() = MaterialTheme.colorScheme.outline
val FintrackColor: Color @Composable get() = MaterialTheme.colorScheme.surface
val FintrackEdgeStrong: Color @Composable get() = MaterialTheme.colorScheme.outline
val FintrackHairline: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
val FintrackBudgetWarning = Color(0xFFC76529)
val FintrackStreakProgress = Color(0xFFE5A141)
val FintrackAssetCompositionGold = Color(0xFFE3A14B)
val FintrackAmber = Color(0xFFC77E12)
val FintrackAmberDeep = Color(0xFFA95B06)
val FintrackAmberSoft = Color(0xFFFFF1CF)
val FintrackBlue = Color(0xFF4388DB)
val FintrackBlueSoft = Color(0xFFDBEAFE)
val FintrackPurple = Color(0xFF9462D8)
val FintrackGold = Color(0xFFEBAE18)
val FintrackGoldSoft = Color(0xFFFFF3C7)

@Immutable
data class FintrackColors(
    val bg0: Color,
    val bg1: Color,
    val bgAccent: Color,
    val cardSurface: Color,
    val raisedSurface: Color,
    val selectedSurface: Color,
    val border: Color,
    val strongBorder: Color,
    val divider: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentDeep: Color,
    val onAccent: Color,
    val balanceSurface: Color = bgAccent,
    val onBalance: Color = text,
    val onBalanceSecondary: Color = Color(0xFFD9F6EB),
    val balanceTile: Color = Color(0xFF126858),
    val highlight: Color = accent,
    val action: Color = accent,
    val onAction: Color = onAccent,
    val destructiveAction: Color = md_theme_light_error,
)

val DarkPalette = FintrackColors(
    bg0 = md_theme_dark_background,
    bg1 = md_theme_dark_surface,
    bgAccent = md_theme_dark_surface,
    cardSurface = md_theme_dark_surface,
    raisedSurface = md_theme_dark_outlineVariant,
    selectedSurface = md_theme_dark_primaryContainer,
    border = md_theme_dark_outlineVariant,
    strongBorder = md_theme_dark_outline,
    divider = md_theme_dark_outlineVariant,
    text = md_theme_dark_onSurface,
    text2 = md_theme_dark_outline,
    text3 = md_theme_dark_outline,
    accent = md_theme_dark_primary,
    accentSoft = md_theme_dark_primaryContainer,
    accentDeep = md_theme_dark_primary,
    onAccent = md_theme_dark_onPrimary,
    balanceSurface = Color(0xFF074F43),
    onBalance = Color.White,
    highlight = Color(0xFFC4FA82),
    action = Color(0xFF06765F),
    onAction = Color.White,
    destructiveAction = Color(0xFFAB3732),
)

val LightPalette = FintrackColors(
    bg0 = md_theme_light_background,
    bg1 = md_theme_light_surface,
    bgAccent = md_theme_light_surface,
    cardSurface = md_theme_light_surface,
    raisedSurface = md_theme_light_outlineVariant,
    selectedSurface = md_theme_light_primaryContainer,
    border = md_theme_light_outlineVariant,
    strongBorder = md_theme_light_outline,
    divider = md_theme_light_outlineVariant,
    text = md_theme_light_onSurface,
    text2 = md_theme_light_outline,
    text3 = md_theme_light_outline,
    accent = md_theme_light_primary,
    accentSoft = md_theme_light_primaryContainer,
    accentDeep = md_theme_light_primary,
    onAccent = md_theme_light_onPrimary,
    balanceSurface = Color(0xFF004F43),
    onBalance = Color.White,
    highlight = Color(0xFFC4FA82),
    action = md_theme_light_primary,
    onAction = Color.White,
)

val LocalFintrackColors = staticCompositionLocalOf { LightPalette }

/** Preview a stored theme without changing the active composition or platform bars. */
fun AppTheme.previewColors(): FintrackColors = when (this) {
    AppTheme.PLAIN_LIGHT -> LightPalette
    AppTheme.PLAIN_DARK -> DarkPalette
}
