package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class ThemeModeTest {

    @ParameterizedTest(name = "{0}, system dark {1}")
    @CsvSource("SYSTEM, false, false", "SYSTEM, true, true", "LIGHT, true, false", "LIGHT, false, false", "DARK, false, true", "DARK, true, true")
    fun `LF-09 light and dark override the system, like the system follows it`(mode: ThemeMode, systemDark: Boolean, dark: Boolean) {
        assertEquals(dark, mode.isDark(systemDark))
    }
}
