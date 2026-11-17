package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.customer
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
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

    private fun CustomersViewModel.type(block: CustomerForm.() -> CustomerForm) = update(state.value.editing!!.form.block())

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

    @Test
    fun `SA-02 a customer is added with name, retailer, phone, address and notes, and the dialog closes`() {
        viewModel.startAdding()

        viewModel.type { copy(name = " Hofladen ", retailer = true, phone = " 0472 1 ", address = " Domplatz 1 ", notes = " Freitag ") }
        viewModel.save()

        val saved = customers.customers.value.single()
        assertEquals(listOf("Hofladen", true, "0472 1", "Domplatz 1", "Freitag"), listOf(saved.name, saved.retailer, saved.phone, saved.address, saved.notes))
        assertNull(state.editing)
    }

    @Test
    fun `SA-02 wrong values show a message at their field and save nothing`() {
        viewModel.startAdding()

        viewModel.type { copy(name = " ", phone = "ab", address = "a".repeat(201)) }
        viewModel.save()

        assertEquals(
            mapOf(CustomerField.NAME to ValidationError.NAME_MISSING, CustomerField.PHONE to ValidationError.PHONE_INVALID, CustomerField.ADDRESS to ValidationError.ADDRESS_TOO_LONG),
            state.editing!!.errors,
        )
        assertEquals(emptyList<Any>(), customers.customers.value)
    }

    @Test
    fun `SA-02 a customer is loaded into the dialog and changed`() {
        customers.customers.value = listOf(shop)

        viewModel.startEditing(shop.meta.id)
        assertEquals(CustomerForm("Hofladen Brixen", true, "0472 123456", "Domplatz 1, Brixen", ""), state.editing!!.form)

        viewModel.type { copy(address = "Dom 2") }
        viewModel.save()

        assertEquals("Dom 2", customers.customers.value.single().address)
    }

    @Test
    fun `SA-02 a customer is made inactive and active again`() {
        customers.customers.value = listOf(customer("Anna"))
        val id = customers.customers.value.single().meta.id

        viewModel.setActive(id, false)
        assertFalse(customers.customers.value.single().active)
        viewModel.setActive(id, true)
        assertTrue(customers.customers.value.single().active)
    }

    @Test
    fun `SA-13 deleting asks first, and the sales keep their reference`() {
        customers.customers.value = listOf(shop)

        viewModel.requestDelete(shop.meta.id)
        assertEquals(shop.meta.id, state.confirmingDelete)
        viewModel.dismissDelete()
        assertEquals(1, customers.customers.value.size)

        viewModel.requestDelete(shop.meta.id)
        viewModel.confirmDelete()

        assertEquals(listOf(shop.meta.id), customers.deleted)
        assertNull(state.confirmingDelete)
    }
}
