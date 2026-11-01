package de.oswaldpitscheider.hivedirector.core.model

/** LF-09: light, dark or like the system, as chosen in the settings. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    /** Whether the app is dark, given whether Android's dark theme is on. */
    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }
}
