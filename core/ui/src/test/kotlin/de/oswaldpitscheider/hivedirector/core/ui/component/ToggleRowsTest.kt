package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Large touch targets and fields read with their label (screens and navigation): the whole row is one control (#103).
@RunWith(AndroidJUnit4::class)
class ToggleRowsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `WA-02 tapping the label of a checkbox row changes it, and the row is read as one checkbox with its label`() {
        composeRule.setContent {
            var on by remember { mutableStateOf(false) }
            CheckboxRow("This is me", on, { on = it })
        }
        val row = composeRule.onNode(hasText("This is me") and isToggleable())
        row.assertIsOff()

        composeRule.onNodeWithText("This is me").performClick()

        row.assertIsOn()
    }

    @Test
    fun `WA-01 tapping the label of a switch row changes it, and the row is read as one switch with its label`() {
        composeRule.setContent {
            var on by remember { mutableStateOf(true) }
            SwitchRow("Still working", on, { on = it })
        }
        val row = composeRule.onNode(hasText("Still working") and isToggleable())
        row.assertIsOn()

        composeRule.onNodeWithText("Still working").performClick()

        row.assertIsOff()
    }
}
