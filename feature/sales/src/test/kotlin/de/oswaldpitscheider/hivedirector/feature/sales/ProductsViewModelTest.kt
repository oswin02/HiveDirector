package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.product
import org.junit.jupiter.api.Assertions.assertEquals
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

    @Test
    fun `SA-01 the products are listed by name with their state`() {
        products.products.value = listOf(product("Waldhonig lose", jarGrams = null, consumerPriceCents = 1_600), product("Blütenhonig 500 g", active = false))

        assertEquals(listOf("Blütenhonig 500 g", "Waldhonig lose"), state.items.map { it.name })
        assertEquals(listOf(false, true), state.items.map { it.active })
        assertEquals(listOf(500, null), state.items.map { it.jarGrams })
    }
}
