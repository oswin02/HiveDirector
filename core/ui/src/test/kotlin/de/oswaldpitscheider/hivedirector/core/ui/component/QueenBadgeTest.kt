package de.oswaldpitscheider.hivedirector.core.ui.component

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ViewRootForTest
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
        assertEquals(QueenColour.BLUE.color().toArgb(), dominantColourOfBadge())
    }

    @Test
    fun `LF-03 without a queen year the badge is an empty outlined circle without text`() {
        composeRule.setContent { MaterialTheme { QueenBadge(queenYear = null) } }

        composeRule.onNodeWithTag(QUEEN_BADGE_TAG).assertExists()
        assertTrue(composeRule.onNodeWithTag(QUEEN_BADGE_TAG).fetchSemanticsNode().children.isEmpty())
    }

    /**
     * The most frequent opaque colour of the badge apart from the background around it. No single pixel decides, so the
     * edge smoothing of a renderer does not matter. The view draws itself into a bitmap: `captureToImage` copies from the
     * window's surface, which stays empty once other test classes have run in the same JVM (#236).
     */
    private fun dominantColourOfBadge(): Int? {
        val view = (composeRule.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val background = bitmap.getPixel(0, 0)
        val counts = HashMap<Int, Int>()
        for (x in 0 until bitmap.width) for (y in 0 until bitmap.height) counts.merge(bitmap.getPixel(x, y), 1, Int::plus)
        return counts.filterKeys { it != background && (it ushr 24) == 0xFF }.maxByOrNull { it.value }?.key
    }
}
