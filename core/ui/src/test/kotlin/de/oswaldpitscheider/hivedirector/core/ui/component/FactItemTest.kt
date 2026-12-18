package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.ui.R
import de.oswaldpitscheider.hivedirector.core.ui.theme.HoneyLightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FactItemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show() = composeRule.setContent {
        MaterialTheme(colorScheme = HoneyLightColorScheme) {
            Column {
                FactItem("Hive", "V-1", Modifier.testTag("link"), onClick = {}, icon = R.drawable.ic_hive)
                FactItem("Queen", "2025", Modifier.testTag("plain"))
            }
        }
    }

    /** The colour a few pixels inside the row's top left corner, past the rounding. */
    private fun background(tag: String): Int {
        val pixels = composeRule.onNodeWithTag(tag).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, 3].toArgb()
    }

    @Test
    fun `LF-11 a row that can be tapped stands on a card in the secondary container colour, a plain row does not`() {
        show()

        // Under load the first capture can still show an undrawn frame, so capture again until the card is there.
        val _ = runCatching {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.waitForIdle()
                background("link") == HoneyLightColorScheme.secondaryContainer.toArgb()
            }
        }
        assertEquals(HoneyLightColorScheme.secondaryContainer.toArgb(), background("link"))
        assertNotEquals(HoneyLightColorScheme.secondaryContainer.toArgb(), background("plain"))
    }

    @Test
    fun `LF-11 a row that can be tapped shows its icon and an arrow at its end, a plain row shows neither`() {
        show()

        composeRule.onAllNodesWithTag(FACT_ARROW_TAG, useUnmergedTree = true).assertCountEquals(1)
        composeRule.onAllNodesWithTag(FACT_ICON_TAG, useUnmergedTree = true).assertCountEquals(1)
        composeRule.onAllNodes(hasTestTag(FACT_ICON_TAG) and hasAnyAncestor(hasClickAction()), useUnmergedTree = true).assertCountEquals(1)
    }
}
