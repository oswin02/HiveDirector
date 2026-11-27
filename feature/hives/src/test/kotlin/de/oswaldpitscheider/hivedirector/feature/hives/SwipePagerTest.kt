package de.oswaldpitscheider.hivedirector.feature.hives

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// HM-46, LO-18: swiping to the left shows the next page; only the page in front is built.
@RunWith(AndroidJUnit4::class)
class SwipePagerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(swipeEnabled: Boolean) = composeRule.setContent {
        SwipePager(SwipeOrder(listOf("A", "B", "C"), start = "A"), swipeEnabled) { Text("Page $it") }
    }

    @Test
    fun `HM-46 LO-18 swiping to the left shows the next page and builds no further one`() {
        show(swipeEnabled = true)
        composeRule.onNodeWithText("Page C").assertDoesNotExist()

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Page B").assertIsDisplayed()
        composeRule.onNodeWithText("Page C").assertDoesNotExist()
    }

    @Test
    fun `LO-18 a page that must not swipe stays where it is`() {
        show(swipeEnabled = false)

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Page A").assertIsDisplayed()
    }
}
