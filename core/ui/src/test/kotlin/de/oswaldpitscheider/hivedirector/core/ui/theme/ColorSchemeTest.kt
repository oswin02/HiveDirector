package de.oswaldpitscheider.hivedirector.core.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

// Screens and navigation, principles: Material 3 with dynamic colour, honey-yellow fallback, light and dark theme.
@RunWith(AndroidJUnit4::class)
class ColorSchemeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `without dynamic colour the light theme uses the honey scheme`() {
        val scheme = hiveDirectorColorScheme(context, darkTheme = false, dynamicColor = false)

        assertEquals(HoneyLightColorScheme, scheme)
    }

    @Test
    fun `without dynamic colour the dark theme uses the dark honey scheme`() {
        val scheme = hiveDirectorColorScheme(context, darkTheme = true, dynamicColor = false)

        assertEquals(HoneyDarkColorScheme, scheme)
    }

    @Test
    fun `with dynamic colour the light theme follows the system colours`() {
        val scheme = hiveDirectorColorScheme(context, darkTheme = false, dynamicColor = true)

        assertSameColours(dynamicLightColorScheme(context), scheme)
    }

    @Test
    fun `with dynamic colour the dark theme follows the system colours`() {
        val scheme = hiveDirectorColorScheme(context, darkTheme = true, dynamicColor = true)

        assertSameColours(dynamicDarkColorScheme(context), scheme)
    }

    @Test
    fun `the dark honey scheme uses the light primary colour as its inverse`() {
        assertNotEquals(HoneyLightColorScheme.primary, HoneyDarkColorScheme.primary)
        assertEquals(HoneyLightColorScheme.primary, HoneyDarkColorScheme.inversePrimary)
    }

    // ColorScheme has no value equality; its toString lists every colour role.
    private fun assertSameColours(expected: ColorScheme, actual: ColorScheme) {
        assertEquals(expected.toString(), actual.toString())
    }
}
