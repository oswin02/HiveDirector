package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.ui.theme.HoneyLightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppTopBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LF-02 the top bar is tinted in the primary container colour`() {
        composeRule.setContent {
            MaterialTheme(colorScheme = HoneyLightColorScheme) { AppTopBar("Völker") }
        }

        // Under load the first capture can still show an undrawn frame, so capture again until the tint is there.
        fun tint(): Int {
            val pixels = composeRule.onRoot().captureToImage().toPixelMap()
            return pixels[pixels.width - 2, 2].toArgb()
        }
        val expected = HoneyLightColorScheme.primaryContainer.toArgb()
        val _ = runCatching { composeRule.waitUntil(timeoutMillis = 10_000) { composeRule.waitForIdle(); tint() == expected } }
        assertEquals(expected, tint())
    }
}
