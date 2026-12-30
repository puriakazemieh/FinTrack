package com.kazemieh.designsystem

import androidx.compose.ui.graphics.Color

enum class AccentPalette(
    val accent: Color,
    val accentSoft: Color,
    val accentDeep: Color,
    val onAccent: Color
) {
    EMERALD(md_theme_dark_primary, md_theme_light_primaryContainer, md_theme_light_primary, md_theme_dark_onPrimary),
    BLUE(Color(0xFF80B8FF), FintrackBlueSoft, Color(0xFF2563EB), Color(0xFF06121F)),
    PURPLE(Color(0xFFBEA0FF), Color(0xFFEDE5FF), Color(0xFF7C3AED), Color(0xFF120C1F)),
    AMBER(Color(0xFFFFBD55), FintrackAmberSoft, Color(0xFFA55707), Color(0xFF1F1405)),
    ROSE(Color(0xFFFB7185), Color(0xFFFFE3E9), Color(0xFFC71948), Color(0xFF1F0A0E)),
    GOLD(FintrackGold, FintrackGoldSoft, Color(0xFF886608), Color(0xFF1F1B05));

    val swatch: Color
        get() = when (this) {
            EMERALD -> Color(0xFF00745E)
            AMBER -> Color(0xFFDE7949)
            PURPLE -> Color(0xFF8447B2)
            BLUE -> Color(0xFF3856BD)
            ROSE, GOLD -> accentDeep
        }

    companion object {
        val Default = EMERALD

        fun fromName(name: String?): AccentPalette =
            entries.firstOrNull { it.name == name } ?: Default
    }
}
