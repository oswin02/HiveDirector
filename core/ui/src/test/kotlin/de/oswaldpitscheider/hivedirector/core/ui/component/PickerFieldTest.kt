package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PickerFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var picked: Int? = null

    private fun show(count: Int) {
        val options = (1..count).map { it to "V-$it" }
        composeRule.setContent { MaterialTheme { PickerField("Hive", options, selected = 1, onSelect = { picked = it }) } }
    }

    @Test
    fun `LO-12 with more than 15 choices the field opens a searchable list that builds only the visible rows`() {
        show(1500)

        composeRule.onNodeWithText("V-1").performClick()

        assertTrue(composeRule.onAllNodesWithText("V-", substring = true).fetchSemanticsNodes().size < 100)
        composeRule.onNode(hasSetTextAction() and hasText("Search")).performTextInput("1499")
        composeRule.onNodeWithText("V-1499").performClick()
        assertEquals(1499, picked)
    }

    @Test
    fun `LO-12 with 15 choices or fewer the field stays a plain dropdown`() {
        show(15)

        composeRule.onNodeWithText("V-1").performClick()

        composeRule.onNodeWithText("V-15").assertExists()
        assertTrue(composeRule.onAllNodes(hasSetTextAction() and hasText("Search")).fetchSemanticsNodes().isEmpty())
    }
}
