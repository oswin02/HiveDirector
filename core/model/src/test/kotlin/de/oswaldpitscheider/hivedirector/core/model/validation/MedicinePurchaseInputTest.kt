package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.PRODUCT_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

// TR-01: a medicine purchase.
class MedicinePurchaseInputTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val input = MedicinePurchaseInput(product = "Oxalsäure 3,5 %", purchasedOn = today)

    @Test
    fun `TR-01 a purchase needs only a product and a date`() {
        val saved = input.toEntity(testMeta(), today).valid()

        assertEquals("Oxalsäure 3,5 %", saved.product)
        assertEquals(today, saved.purchasedOn)
        assertNull(saved.batchNumber)
    }

    @Test
    fun `TR-01 all fields are kept, trimmed, and empty ones are not set`() {
        val saved = input.copy(
            product = "  Oxalsäure ", activeIngredient = " Oxalsäure-Dihydrat ", batchNumber = "B-17 ", supplier = " Huber", quantity = " 2 × 1 l ", notes = "  ",
        ).toEntity(testMeta(), today).valid()

        assertEquals(listOf("Oxalsäure", "Oxalsäure-Dihydrat", "B-17", "Huber", "2 × 1 l", null), listOf(saved.product, saved.activeIngredient, saved.batchNumber, saved.supplier, saved.quantity, saved.notes))
    }

    @Test
    fun `TR-01 a missing product is rejected`() {
        input.copy(product = " ").toEntity(testMeta(), today).assertRejectedWithExactly(PRODUCT_MISSING)
    }

    @Test
    fun `TR-01 a purchase date in the future is rejected, today is fine`() {
        input.copy(purchasedOn = today.plusDays(1)).toEntity(testMeta(), today).assertRejectedWithExactly(DATE_IN_FUTURE)
        input.copy(purchasedOn = today).toEntity(testMeta(), today).valid()
    }
}
