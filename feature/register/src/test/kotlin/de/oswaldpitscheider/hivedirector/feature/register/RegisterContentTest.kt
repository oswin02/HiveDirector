package de.oswaldpitscheider.hivedirector.feature.register

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterPurchaseRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterTreatmentRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterYear
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

// TR-04 to TR-06: the register screen.
@RunWith(AndroidJUnit4::class)
class RegisterContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun text(resId: Int) = context.getString(resId)

    private val purchase = MedicinePurchase(testMeta(), "Oxalsäure 3,5 %", batchNumber = "B-17", purchasedOn = LocalDate.of(2026, 6, 1), supplier = "Huber", quantity = "2 × 1 l")
    private val treatment = Treatment(testMeta(), UUID(0, 1), LocalDate.of(2026, 7, 20), null, "Oxalsäure", "50 ml", 0, null, null, purchase.meta.id)
    private val state = RegisterState(
        loading = false, years = listOf(2026, 2025), year = 2026,
        data = RegisterYear(
            2026,
            listOf(RegisterTreatmentRow(treatment, "Linde", "Hans", purchase)),
            listOf(RegisterPurchaseRow(purchase, receipts = 2)),
        ),
    )

    private class Calls {
        val years = mutableListOf<Int>()
        var add = 0
        val purchases = mutableListOf<UUID>()
        val treatments = mutableListOf<Treatment>()
        var export = 0
    }

    private fun show(state: RegisterState, calls: Calls = Calls()): Calls {
        composeRule.setContent {
            MaterialTheme {
                RegisterContent(
                    state = state, exporting = false,
                    onYear = { calls.years += it }, onAddPurchase = { calls.add++ }, onOpenPurchase = { calls.purchases += it },
                    onOpenTreatment = { calls.treatments += it }, onExport = { calls.export++ },
                )
            }
        }
        return calls
    }

    @Test
    fun `TR-04 the treatments of the year show with colony, product, dose, batch, supplier and person`() {
        show(state)

        composeRule.onNodeWithText("Linde · Oxalsäure", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("50 ml", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("B-17", substring = true).assertCountEquals(2)
        composeRule.onNodeWithText("Hans", substring = true).assertIsDisplayed()
    }

    @Test
    fun `TR-04 the purchases of the year show with batch, supplier, quantity and receipts`() {
        show(state)

        composeRule.onNodeWithText("Oxalsäure 3,5 %", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("2 × 1 l", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("2 receipts", substring = true).assertIsDisplayed()
    }

    @Test
    fun `TR-04 the years can be chosen, and a tap on one reports it`() {
        val calls = show(state)

        composeRule.onNodeWithText("2025").performClick()

        assertEquals(listOf(2025), calls.years)
    }

    @Test
    fun `TR-06 the register says it is the own record and not the official register`() {
        show(state)

        composeRule.onNodeWithText(text(R.string.register_own_record)).assertIsDisplayed()
    }

    @Test
    fun `TR-01 TR-05 the buttons add a purchase and export the PDF, rows open their record`() {
        val calls = show(state)

        composeRule.onNodeWithText(text(R.string.register_add_purchase)).performClick()
        composeRule.onNodeWithText(text(R.string.register_export)).performClick()
        composeRule.onNodeWithText("Oxalsäure 3,5 %", substring = true).performClick()
        composeRule.onNodeWithText("Linde · Oxalsäure", substring = true).performClick()

        assertEquals(listOf(1, 1), listOf(calls.add, calls.export))
        assertEquals(listOf(purchase.meta.id), calls.purchases)
        assertEquals(listOf(treatment), calls.treatments)
    }

    @Test
    fun `an empty year says there is nothing in it`() {
        show(state.copy(data = RegisterYear(2026, emptyList(), emptyList())))

        composeRule.onNodeWithText(text(R.string.register_empty)).assertIsDisplayed()
    }
}
