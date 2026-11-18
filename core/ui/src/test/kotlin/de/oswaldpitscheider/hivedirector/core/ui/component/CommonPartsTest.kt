package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import de.oswaldpitscheider.hivedirector.core.ui.R
import de.oswaldpitscheider.hivedirector.core.ui.theme.HoneyLightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

// The shared parts for recurring UI elements (docs/05-ui/ui-patterns.md).
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CommonPartsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun show(content: @Composable () -> Unit) = composeRule.setContent {
        MaterialTheme(colorScheme = HoneyLightColorScheme) { Column { content() } }
    }

    @Test
    fun `LF-12 the add action is a plus symbol that names what it adds`() {
        var added = 0
        show { AddAction("Add sale", onClick = { added++ }) }

        composeRule.onNodeWithContentDescription("Add sale").performClick()

        assertEquals(1, added)
    }

    @Test
    fun `LF-22 the share action is a symbol that says what is shared and how`() {
        var shared = 0
        show { ShareAction(ShareFormat.CSV, onClick = { shared++ }) }

        composeRule.onNodeWithContentDescription(context.getString(R.string.core_ui_share_csv)).performClick()

        assertEquals(1, shared)
        assertEquals(
            listOf("Share as CSV", "Share as PDF", "Share as ZIP"),
            listOf(R.string.core_ui_share_csv, R.string.core_ui_share_pdf, R.string.core_ui_share_zip).map(context::getString),
        )
    }

    @Test
    fun `LF-22 the menu of the top bar opens with its entries and closes after one is chosen`() {
        val chosen = mutableListOf<String>()
        show { MoreMenu(listOf(MenuEntry("Products") { chosen += "Products" }, MenuEntry("Customers") { chosen += "Customers" })) }

        composeRule.onNodeWithContentDescription(context.getString(R.string.core_ui_more_actions)).performClick()
        composeRule.onNodeWithText("Customers").performClick()

        assertEquals(listOf("Customers"), chosen)
        composeRule.onNodeWithText("Products").assertDoesNotExist()
    }

    @Test
    fun `LF-26 the period row shows previous, the period and next, with next disabled in the current period`() {
        var moves = 0
        show { PeriodRow("November 2026", onPrevious = { moves-- }, onNext = { moves++ }, canGoNext = false) }

        composeRule.onNodeWithText("November 2026").assertExists()
        composeRule.onNodeWithText("‹ " + context.getString(R.string.core_ui_previous)).assertIsEnabled().performClick()
        composeRule.onNodeWithText(context.getString(R.string.core_ui_next) + " ›").assertIsNotEnabled()

        assertEquals(-1, moves)
    }

    @Test
    fun `LF-24 a warning is drawn in the tertiary colour, not the error colour, and says that saving stays possible`() {
        show { WarningText("More sold than on stock.") }

        composeRule.onNodeWithText("More sold than on stock. " + context.getString(R.string.core_ui_warning_saving_possible)).assertExists()
        val icon = composeRule.onNodeWithTag(WARNING_ICON_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val colours = (0 until icon.width).flatMap { x -> (0 until icon.height).map { y -> icon[x, y].toArgb() } }.toSet()
        assertTrue("the symbol is tertiary", HoneyLightColorScheme.tertiary.toArgb() in colours)
        assertFalse("nothing is in the error colour", hasColourNear(HoneyLightColorScheme.error))
    }

    @Test
    fun `LF-25 a lasting hint is one line in the normal text colour with one action`() {
        var opened = 0
        show { HintRow("The business folder is not connected.", action = "Connect", onAction = { opened++ }) }

        composeRule.onNodeWithText("Connect").performClick()

        assertEquals(1, opened)
        assertFalse("nothing is in the error colour", hasColourNear(HoneyLightColorScheme.error))
    }

    @Test
    fun `EV-09 a chart has a description for screen readers, the table beside it holds the numbers with its header first`() {
        show {
            BarChart(listOf(BarGroup("Linde", listOf(31)), BarGroup("Bach", listOf(6))), description = "Kilograms per apiary: Linde 31 kg; Bach 6 kg")
            DataTable(listOf(listOf("Apiary", "kg"), listOf("Linde", "31"), listOf("Bach", "6")))
        }

        composeRule.onNodeWithContentDescription("Kilograms per apiary: Linde 31 kg; Bach 6 kg").assertExists()
        listOf("Apiary", "kg", "31").forEach { composeRule.onNodeWithText(it).assertExists() }
        assertEquals("the chart labels its bar, the table names its row", 2, composeRule.onAllNodesWithText("Linde").fetchSemanticsNodes().size)
    }

    /** Whether a pixel of the whole content is close to [colour], allowing for the softened edges of letters. */
    private fun hasColourNear(colour: Color): Boolean {
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val target = colour.toArgb()
        fun channel(argb: Int, shift: Int) = (argb shr shift) and 0xFF
        return (0 until pixels.width).any { x ->
            (0 until pixels.height).any { y ->
                val p = pixels[x, y].toArgb()
                listOf(16, 8, 0).all { abs(channel(p, it) - channel(target, it)) < 24 }
            }
        }
    }
}
