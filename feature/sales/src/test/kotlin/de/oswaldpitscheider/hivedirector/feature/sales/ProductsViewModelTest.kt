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

// SA-01: the products honey is sold as.
class ProductsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val products = FakeProductRepository()
    private val viewModel by lazy { ProductsViewModel(products) }
    private val state get() = viewModel.state.value

    private fun ProductsViewModel.type(block: ProductForm.() -> ProductForm) = update(state.value.editing!!.form.block())

    @Test
    fun `SA-01 the products are listed by name with their state`() {
        products.products.value = listOf(product("Waldhonig lose", jarGrams = null, consumerPriceCents = 1_600), product("Blütenhonig 500 g", active = false))

        assertEquals(listOf("Blütenhonig 500 g", "Waldhonig lose"), state.items.map { it.name })
        assertEquals(listOf(false, true), state.items.map { it.active })
        assertEquals(listOf(500, null), state.items.map { it.jarGrams })
    }

    @Test
    fun `SA-01 a product with a jar size and two prices is added, and the dialog closes`() {
        viewModel.startAdding()

        viewModel.type { copy(name = " Blütenhonig 500 g ", honeyType = "Blüte", jarGrams = "500", consumerPrice = "8", retailerPrice = "6,5") }
        viewModel.save()

        val saved = products.products.value.single()
        assertEquals(listOf("Blütenhonig 500 g", "Blüte", 500, 800, 650), listOf(saved.name, saved.honeyType, saved.jarGrams, saved.consumerPriceCents, saved.retailerPriceCents))
        assertNull(state.editing)
    }

    @Test
    fun `SA-01 a product without a jar size is loose honey sold by the kilogram, without a retailer price it has one price`() {
        viewModel.startAdding()

        viewModel.type { copy(name = "Waldhonig lose", consumerPrice = "16") }
        viewModel.save()

        val saved = products.products.value.single()
        assertNull(saved.jarGrams)
        assertNull(saved.retailerPriceCents)
        assertEquals(1_600, saved.consumerPriceCents)
    }

    @Test
    fun `SA-01 wrong values show a message at their field and save nothing`() {
        viewModel.startAdding()

        viewModel.type { copy(name = " ", jarGrams = "abc", consumerPrice = "viel", retailerPrice = "1,234") }
        viewModel.save()

        assertEquals(
            mapOf(
                ProductField.NAME to ValidationError.NAME_MISSING,
                ProductField.JAR_SIZE to ValidationError.JAR_SIZE_INVALID,
                ProductField.CONSUMER_PRICE to ValidationError.NUMBER_INVALID_FORMAT,
                ProductField.RETAILER_PRICE to ValidationError.NUMBER_TOO_MANY_DECIMALS,
            ),
            state.editing!!.errors,
        )
        assertEquals(emptyList<Any>(), products.products.value)
    }

    @Test
    fun `SA-01 a price of zero is allowed, an empty consumer price is not`() {
        viewModel.startAdding()
        viewModel.type { copy(name = "Geschenk", consumerPrice = "0") }
        viewModel.save()
        assertEquals(0, products.products.value.single().consumerPriceCents)

        viewModel.startAdding()
        viewModel.type { copy(name = "Anderes", consumerPrice = "") }
        viewModel.save()
        assertEquals(ValidationError.AMOUNT_MISSING, state.editing!!.errors[ProductField.CONSUMER_PRICE])
    }

    @Test
    fun `SA-01 a name another product has is refused at the name`() {
        products.products.value = listOf(product("Honig"))
        viewModel.startAdding()

        viewModel.type { copy(name = "honig", consumerPrice = "5") }
        viewModel.save()

        assertEquals(ValidationError.PRODUCT_NAME_TAKEN, state.editing!!.errors[ProductField.NAME])
    }

    @Test
    fun `SA-01 a product is loaded into the dialog and changed`() {
        val honey = product("Blütenhonig", honeyType = "Blüte", consumerPriceCents = 800, retailerPriceCents = 650)
        products.products.value = listOf(honey)

        viewModel.startEditing(honey.meta.id)
        val separator = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
        assertEquals(ProductForm("Blütenhonig", "Blüte", "500", "8", "6${separator}5"), state.editing!!.form)

        viewModel.type { copy(consumerPrice = "9") }
        viewModel.save()

        assertEquals(900, products.products.value.single().consumerPriceCents)
        assertNull(state.editing)
    }

    @Test
    fun `SA-01 a product is made inactive and active again`() {
        val honey = product("Honig")
        products.products.value = listOf(honey)

        viewModel.setActive(honey.meta.id, false)
        assertFalse(products.products.value.single().active)
        viewModel.setActive(honey.meta.id, true)
        assertTrue(products.products.value.single().active)
    }

    @Test
    fun `SA-13 deleting asks first, and the sales keep their reference`() {
        val honey = product("Honig")
        products.products.value = listOf(honey)

        viewModel.requestDelete(honey.meta.id)
        assertEquals(honey.meta.id, state.confirmingDelete)
        viewModel.dismissDelete()
        assertNull(state.confirmingDelete)
        assertEquals(1, products.products.value.size)

        viewModel.requestDelete(honey.meta.id)
        viewModel.confirmDelete()

        assertEquals(listOf(honey.meta.id), products.deleted)
        assertNull(state.confirmingDelete)
    }

    @Test
    fun `SA-01 cancelling closes the dialog`() {
        viewModel.startAdding()

        viewModel.cancel()

        assertNull(state.editing)
    }
}
