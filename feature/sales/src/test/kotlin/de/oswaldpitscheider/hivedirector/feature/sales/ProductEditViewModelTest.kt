package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.product
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// SA-01, LF-14: a product is added and changed on a screen of its own.
class ProductEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val products = FakeProductRepository()

    private fun viewModel(id: UUID? = null) = ProductEditViewModel(id, products)

    private fun ProductEditViewModel.type(block: ProductForm.() -> ProductForm) = update(state.value.form.block())

    @Test
    fun `SA-01 LF-14 a product with a jar size and two prices is added, and the screen closes`() {
        val edit = viewModel()
        assertTrue(edit.state.value.isNew)

        edit.type { copy(name = " Blütenhonig 500 g ", honeyType = "Blüte", jarGrams = "500", consumerPrice = "8", retailerPrice = "6,5") }
        edit.save()

        val saved = products.products.value.single()
        assertEquals(listOf("Blütenhonig 500 g", "Blüte", 500, 800, 650), listOf(saved.name, saved.honeyType, saved.jarGrams, saved.consumerPriceCents, saved.retailerPriceCents))
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-01 a product without a jar size is loose honey sold by the kilogram, without a retailer price it has one price`() {
        val edit = viewModel()

        edit.type { copy(name = "Waldhonig lose", consumerPrice = "16") }
        edit.save()

        val saved = products.products.value.single()
        assertNull(saved.jarGrams)
        assertNull(saved.retailerPriceCents)
        assertEquals(1_600, saved.consumerPriceCents)
    }

    @Test
    fun `SA-01 wrong values show a message at their field and save nothing`() {
        val edit = viewModel()

        edit.type { copy(name = " ", jarGrams = "abc", consumerPrice = "viel", retailerPrice = "1,234") }
        edit.save()

        assertEquals(
            mapOf(
                ProductField.NAME to ValidationError.NAME_MISSING,
                ProductField.JAR_SIZE to ValidationError.JAR_SIZE_INVALID,
                ProductField.CONSUMER_PRICE to ValidationError.NUMBER_INVALID_FORMAT,
                ProductField.RETAILER_PRICE to ValidationError.NUMBER_TOO_MANY_DECIMALS,
            ),
            edit.state.value.errors,
        )
        assertEquals(emptyList<Any>(), products.products.value)
        assertFalse(edit.state.value.closed)
    }

    @Test
    fun `SA-01 a price of zero is allowed, an empty consumer price is not`() {
        val gift = viewModel()
        gift.type { copy(name = "Geschenk", consumerPrice = "0") }
        gift.save()
        assertEquals(0, products.products.value.single().consumerPriceCents)

        val other = viewModel()
        other.type { copy(name = "Anderes", consumerPrice = "") }
        other.save()
        assertEquals(ValidationError.AMOUNT_MISSING, other.state.value.errors[ProductField.CONSUMER_PRICE])
    }

    @Test
    fun `SA-01 a name another product has is refused at the name`() {
        products.products.value = listOf(product("Honig"))
        val edit = viewModel()

        edit.type { copy(name = "honig", consumerPrice = "5") }
        edit.save()

        assertEquals(ValidationError.PRODUCT_NAME_TAKEN, edit.state.value.errors[ProductField.NAME])
    }

    @Test
    fun `SA-01 a product is loaded with its prices in two decimals and changed`() {
        val honey = product("Blütenhonig", honeyType = "Blüte", consumerPriceCents = 800, retailerPriceCents = 650)
        products.products.value = listOf(honey)

        val edit = viewModel(honey.meta.id)
        val separator = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
        assertEquals(ProductForm("Blütenhonig", "Blüte", "500", "8", "6${separator}50"), edit.state.value.form)
        assertFalse(edit.state.value.isNew)

        edit.type { copy(consumerPrice = "9") }
        edit.save()

        assertEquals(900, products.products.value.single().consumerPriceCents)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-01 LF-23 a product is made inactive and active again in its form, not in the list`() {
        val honey = product("Honig")
        products.products.value = listOf(honey)

        val edit = viewModel(honey.meta.id)
        edit.type { copy(active = false) }
        edit.save()
        assertFalse(products.products.value.single().active)

        val again = viewModel(honey.meta.id)
        assertFalse(again.state.value.form.active)
        again.type { copy(active = true) }
        again.save()
        assertTrue(products.products.value.single().active)
    }

    @Test
    fun `SA-13 LF-13 deleting is in the form and asks first, and the sales keep their reference`() {
        val honey = product("Honig")
        products.products.value = listOf(honey)
        val edit = viewModel(honey.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.dismissDelete()
        assertFalse(edit.state.value.confirmingDelete)
        assertEquals(1, products.products.value.size)

        edit.requestDelete()
        edit.confirmDelete()

        assertEquals(listOf(honey.meta.id), products.deleted)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-01 a product that no longer exists closes the screen`() {
        assertTrue(viewModel(UUID(0, 99)).state.value.closed)
    }
}
