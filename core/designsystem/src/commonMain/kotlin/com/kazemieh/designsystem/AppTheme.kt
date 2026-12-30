package com.kazemieh.designsystem

enum class ThemeMode {
    MANUAL,
    SYSTEM,
    SUNRISE_SUNSET,
    CUSTOM_TIME
}

enum class AppTheme {
    PLAIN_LIGHT,
    PLAIN_DARK;

    val isDark: Boolean get() = this == PLAIN_DARK

    fun toggleDark(): AppTheme = if (isDark) PLAIN_LIGHT else PLAIN_DARK
    fun toDark(): AppTheme = PLAIN_DARK
    fun toLight(): AppTheme = PLAIN_LIGHT

    companion object {
        /** Preserve brightness for preferences written by earlier app versions. */
        fun fromPreference(name: String?): AppTheme = when (name) {
            PLAIN_DARK.name, "GLASS_DARK" -> PLAIN_DARK
            else -> PLAIN_LIGHT
        }
    }
}
