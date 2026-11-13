package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// VL-09: the line that the logbook is no official one.
@RunWith(AndroidJUnit4::class)
class OwnRecordNoteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `VL-09 the logbook says that it is the own record and no official logbook`() {
        composeRule.setContent { OwnRecordNote() }

        composeRule.onNodeWithText("does not claim that it meets the formal requirements", substring = true).assertIsDisplayed()
    }
}
