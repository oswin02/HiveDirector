package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// SA-02: the customers of the operation.
class CustomersViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val customers = FakeCustomerRepository()
    private val viewModel by lazy { CustomersViewModel(customers) }
    private val state get() = viewModel.state.value

    private val shop = Customer(testMeta(), "Hofladen Brixen", true, "0472 123456", "Domplatz 1, Brixen")
    private val anna = Customer(testMeta(), "Anna Huber", false, "0471 999", null)

    @Test
    fun `SA-02 the customers are listed by name`() {
        customers.customers.value = listOf(shop, anna)

        assertEquals(listOf("Anna Huber", "Hofladen Brixen"), state.rows.map { it.name })
        assertEquals(listOf(false, true), state.rows.map { it.retailer })
        assertFalse(state.loading)
    }

    @Test
    fun `SA-02 the list can be searched by name, phone and address, ignoring case`() {
        customers.customers.value = listOf(shop, anna)

        viewModel.search("brixen")
        assertEquals(listOf("Hofladen Brixen"), state.rows.map { it.name })

        viewModel.search("0471")
        assertEquals(listOf("Anna Huber"), state.rows.map { it.name })

        viewModel.search("domplatz")
        assertEquals(listOf("Hofladen Brixen"), state.rows.map { it.name })
        assertTrue(state.any)

        viewModel.search("zzz")
        assertTrue(state.rows.isEmpty())
        assertTrue(state.any)
    }
}
