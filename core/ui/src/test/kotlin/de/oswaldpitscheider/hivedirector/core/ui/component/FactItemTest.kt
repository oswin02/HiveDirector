package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FactItemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LF-11 a row that can be tapped shows an arrow at its end, a row that cannot shows none`() {
        composeRule.setContent {
            Column {
                FactItem("Hive", "V-1", onClick = {})
                FactItem("Queen", "2025")
            }
        }

        composeRule.onAllNodesWithTag(FACT_ARROW_TAG, useUnmergedTree = true).assertCountEquals(1)
        composeRule.onAllNodes(hasTestTag(FACT_ARROW_TAG) and hasAnyAncestor(hasClickAction()), useUnmergedTree = true).assertCountEquals(1)
    }
}
