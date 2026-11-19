package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QueenBadgeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LF-03 the badge is filled in the marking colour and shows the last two digits of the year`() {
        composeRule.setContent { MaterialTheme { QueenBadge(queenYear = 2025) } }

        composeRule.onNodeWithText("25").assertExists()
        composeRule.waitForIdle()
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        // The most frequent colour of the badge, apart from the background around it, is the marking colour; no single pixel
        // decides, so the edge smoothing of a renderer does not matter.
        val background = pixels[0, 0].toArgb()
        val counts = HashMap<Int, Int>()
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) counts.merge(pixels[x, y].toArgb(), 1, Int::plus)
        val dominant = counts.filterKeys { it != background && (it ushr 24) == 0xFF }.maxByOrNull { it.value }!!.key
        assertEquals(QueenColour.BLUE.color().toArgb(), dominant)
    }

    @Test
    fun `LF-03 without a queen year the badge is an empty outlined circle without text`() {
        composeRule.setContent { MaterialTheme { QueenBadge(queenYear = null) } }

        composeRule.onNodeWithTag(QUEEN_BADGE_TAG).assertExists()
        assertTrue(composeRule.onNodeWithTag(QUEEN_BADGE_TAG).fetchSemanticsNode().children.isEmpty())
    }
}
