package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// BT-02, BT-06: a score with a described scale, the scores on the left with a point for each half step between them,
// the descriptions on the right. The value is in half points (2 to 8).
@RunWith(AndroidJUnit4::class)
class ScoreFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableStateOf<Int?>(null)

    private fun show() = composeRule.setContent {
        ScoreField(
            label = "Sanftmut",
            descriptions = listOf("sehr sanft", "sanft", "nervös", "bösartig"),
            halves = value,
            onChange = { value = it },
        )
    }

    private fun half(halves: Int) = composeRule.onNodeWithContentDescription(scoreText(halves))

    @Test
    fun `BT-02 the label, the four scores with their descriptions and the points between them are shown at once`() {
        show()

        composeRule.onNodeWithText("Sanftmut").assertExists()
        listOf("sehr sanft", "sanft", "nervös", "bösartig").forEach { composeRule.onNodeWithText(it).assertExists() }
        listOf("4", "3", "2", "1").forEach { composeRule.onNodeWithText(it).assertExists() }
        listOf(7, 5, 3).forEach { half(it).assertExists() }
    }

    @Test
    fun `BT-02 one tap on a line picks its score, and the line is marked`() {
        show()

        composeRule.onNodeWithText("sanft").performClick()

        assertEquals(6, value)
        composeRule.onNodeWithText("sanft").assertIsSelected()
        composeRule.onNodeWithText("nervös").assertIsNotSelected()
    }

    @Test
    fun `BT-02 one tap on the point between two scores picks the half step, and no line is marked`() {
        show()

        half(5).performClick()

        assertEquals(5, value)
        half(5).assertIsSelected()
        composeRule.onNodeWithText("sanft").assertIsNotSelected()
        composeRule.onNodeWithText("nervös").assertIsNotSelected()
    }

    @Test
    fun `BT-02 tapping the chosen score or the chosen point again removes it`() {
        show()
        composeRule.onNodeWithText("nervös").performClick()
        composeRule.onNodeWithText("nervös").performClick()
        assertNull(value)

        half(7).performClick()
        assertEquals(7, value)
        half(7).performClick()

        assertNull(value)
    }

    @Test
    fun `BT-02 another choice replaces the one before, up to the score 4 and down to the score 1`() {
        show()
        composeRule.onNodeWithText("bösartig").performClick()
        assertEquals(2, value)

        composeRule.onNodeWithText("sehr sanft").performClick()

        assertEquals(8, value)
        composeRule.onNodeWithText("sehr sanft").assertIsSelected()
        composeRule.onNodeWithText("bösartig").assertIsNotSelected()
    }
}
