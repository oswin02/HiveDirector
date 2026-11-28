package de.oswaldpitscheider.hivedirector.feature.register

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterYear
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// LF-12, LF-22, LF-26: the frame of the register screen is built from the shared parts.
@RunWith(AndroidJUnit4::class)
class RegisterScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val exported = mutableListOf<Int>()
    private var added = 0

    private fun show() {
        val exporter = object : RegisterExporter {
            override suspend fun export(year: RegisterYear): String? {
                exported += year.year
                return null
            }
        }
        val viewModel = RegisterViewModel(
            FakeTreatmentRepository(), FakeMedicinePurchaseRepository(), FakeAttachmentRepository(), FakeColonyRepository(), FakePersonRepository(),
            exporter, TEST_CLOCK, TEST_ZONE,
        )
        composeRule.setContent {
            MaterialTheme {
                RegisterScreen(onBack = {}, onAddPurchase = { added++ }, onOpenPurchase = {}, onOpenTreatment = {}, viewModel = viewModel)
            }
        }
    }

    @Test
    fun `LF-12 TR-01 a purchase is added with the plus in the top bar, without a wide button`() {
        show()

        composeRule.onNodeWithText("Add purchase").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Add purchase").performClick()

        assertEquals(1, added)
    }

    @Test
    fun `LF-22 TR-05 the PDF of the shown year is shared with the share symbol in the top bar, without an export button`() {
        show()

        composeRule.onNodeWithText("Export PDF").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Share as PDF").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(2026), exported)
    }

    @Test
    fun `LF-26 TR-04 the year is changed in the period row, and Next is disabled in the current year`() {
        show()

        composeRule.onNodeWithText("2026").assertIsDisplayed()
        composeRule.onNodeWithText("Next ›").assertIsNotEnabled()
        composeRule.onNodeWithText("‹ Previous").performClick()
        composeRule.onNodeWithText("2025").assertIsDisplayed()
        composeRule.onNodeWithText("Next ›").assertIsEnabled().performClick()
        composeRule.onNodeWithText("2026").assertIsDisplayed()
    }
}
