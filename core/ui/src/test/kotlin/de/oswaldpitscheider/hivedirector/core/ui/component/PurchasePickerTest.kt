package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// TR-03, TR-09: the choice of the purchase of a medicine.
@RunWith(AndroidJUnit4::class)
class PurchasePickerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun purchase(product: String, batch: String?) = MedicinePurchase(
        RecordMeta.create(UUID.randomUUID(), Instant.parse("2026-06-01T00:00:00Z"), UUID(0, 1)), product, batchNumber = batch, purchasedOn = LocalDate.of(2026, 6, 1),
    )

    private val oxalic = purchase("Oxalsäure 3,5 %", "B-17")
    private val formic = purchase("Ameisensäure", null)

    @Test
    fun `TR-03 the field is labelled Medicine from and shows no purchase until one is chosen`() {
        composeRule.setContent { MaterialTheme { PurchasePicker(listOf(oxalic, formic), selected = null, onSelect = {}) } }

        composeRule.onNodeWithText("Medicine from").assertIsDisplayed()
        composeRule.onNodeWithText("No purchase").assertIsDisplayed()
    }

    @Test
    fun `TR-03 the purchases show with date, product and batch and choosing one reports it`() {
        var picked: UUID? = null
        composeRule.setContent { MaterialTheme { PurchasePicker(listOf(oxalic, formic), selected = null, onSelect = { picked = it }) } }

        composeRule.onNodeWithText("No purchase").performClick()
        composeRule.onNodeWithText("Jun 1, 2026 · Oxalsäure 3,5 % · B-17").performClick()

        assertEquals(oxalic.meta.id, picked)
    }

    @Test
    fun `TR-03 a purchase without a batch shows date and product, and no purchase can be chosen again`() {
        var picked: UUID? = oxalic.meta.id
        composeRule.setContent { MaterialTheme { PurchasePicker(listOf(oxalic, formic), selected = oxalic.meta.id, onSelect = { picked = it }) } }

        composeRule.onNodeWithText("Jun 1, 2026 · Oxalsäure 3,5 % · B-17").performClick()
        composeRule.onNodeWithText("Jun 1, 2026 · Ameisensäure").assertIsDisplayed()
        composeRule.onNodeWithText("No purchase").performClick()

        assertEquals(null, picked)
    }
}
