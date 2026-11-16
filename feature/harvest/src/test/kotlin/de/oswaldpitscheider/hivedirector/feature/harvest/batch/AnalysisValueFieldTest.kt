package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// HQ-04: next to each value the analysis shows its verdict, once.
@RunWith(AndroidJUnit4::class)
class AnalysisValueFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `HQ-04 a value above the limit says too high once`() {
        composeRule.setContent { AnalysisValueField("Water (%)", "19,5", Verdict.TOO_HIGH, null) {} }

        composeRule.onAllNodesWithText("Too high").assertCountEquals(1)
    }

    @Test
    fun `HQ-04 a value below the limit says too low once`() {
        composeRule.setContent { AnalysisValueField("Diastase number (Schade)", "4", Verdict.TOO_LOW, null) {} }

        composeRule.onAllNodesWithText("Too low").assertCountEquals(1)
    }

    @Test
    fun `HQ-04 a value within the limit says so once`() {
        composeRule.setContent { AnalysisValueField("HMF (mg/kg)", "5", Verdict.WITHIN, null) {} }

        composeRule.onAllNodesWithText("Within the limit").assertCountEquals(1)
    }
}
