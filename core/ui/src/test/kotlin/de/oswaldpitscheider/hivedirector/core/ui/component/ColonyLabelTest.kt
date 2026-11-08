package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class ColonyLabelTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LO-08 a colony is shown by its display name`() {
        composeRule.setContent { Text(colonyLabel("V-2026-014")) }

        composeRule.onNodeWithText("V-2026-014").assertExists()
    }

    @Test
    fun `LO-08 without a display name the screen says Colony without name`() {
        composeRule.setContent { Text(colonyLabel(null)) }

        composeRule.onNodeWithText("Colony without name").assertExists()
    }

    @Test
    @Config(qualifiers = "de")
    fun `LO-08 without a display name the German screen says Volk ohne Namen`() {
        composeRule.setContent { Text(colonyLabel(null)) }

        composeRule.onNodeWithText("Volk ohne Namen").assertExists()
    }
}
