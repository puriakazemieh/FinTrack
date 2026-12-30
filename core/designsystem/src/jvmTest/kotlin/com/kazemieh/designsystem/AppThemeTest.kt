package com.kazemieh.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals

class AppThemeTest {
    @Test
    fun restoresOnlyPlainThemesAndPreservesLegacyBrightness() {
        assertEquals(listOf(AppTheme.PLAIN_LIGHT, AppTheme.PLAIN_DARK), AppTheme.entries)
        for (value in listOf(null, "unknown", "GLASS_LIGHT", "PLAIN_LIGHT")) {
            assertEquals(AppTheme.PLAIN_LIGHT, AppTheme.fromPreference(value))
        }
        for (value in listOf("GLASS_DARK", "PLAIN_DARK")) {
            assertEquals(AppTheme.PLAIN_DARK, AppTheme.fromPreference(value))
        }
        for (theme in AppTheme.entries) {
            assertEquals(!theme.isDark, theme.toggleDark().isDark)
            assertEquals(theme, theme.toggleDark().toggleDark())
        }
    }

    @Test
    fun palettesUseOpaqueSurfacesAndContent() {
        for (theme in AppTheme.entries) with(theme.previewColors()) {
            listOf(bg0, bg1, bgAccent, cardSurface, raisedSurface, selectedSurface, border,
                strongBorder, divider, text, text2, text3, accent, accentSoft, accentDeep,
                onAccent, balanceSurface, balanceTile, onBalance, highlight, action, onAction
            ).forEach { assertEquals(1f, it.alpha) }
        }
        for (palette in AccentPalette.entries) with(palette) {
            listOf(swatch, accent, accentSoft, accentDeep, onAccent).forEach { assertEquals(1f, it.alpha) }
        }
    }
}
