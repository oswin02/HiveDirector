package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// SA-02, LF-14: a customer is added and changed on a screen of its own.
class CustomerEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val customers = FakeCustomerRepository()

    private fun viewModel(id: UUID? = null) = CustomerEditViewModel(id, customers)

    private fun CustomerEditViewModel.type(block: CustomerForm.() -> CustomerForm) = update(state.value.form.block())

    private val shop = Customer(testMeta(), "Hofladen Brixen", true, "0472 123456", "Domplatz 1, Brixen")

    @Test
    fun `SA-02 LF-14 a customer is added with name, retailer, phone, address and notes, and the screen closes`() {
        val edit = viewModel()
        assertTrue(edit.state.value.isNew)

        edit.type { copy(name = " Hofladen ", retailer = true, phone = " 0472 1 ", address = " Domplatz 1 ", notes = " Freitag ") }
        edit.save()

        val saved = customers.customers.value.single()
        assertEquals(listOf("Hofladen", true, "0472 1", "Domplatz 1", "Freitag"), listOf(saved.name, saved.retailer, saved.phone, saved.address, saved.notes))
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-02 wrong values show a message at their field and save nothing`() {
        val edit = viewModel()

        edit.type { copy(name = " ", phone = "ab", address = "a".repeat(201)) }
        edit.save()

        assertEquals(
            mapOf(CustomerField.NAME to ValidationError.NAME_MISSING, CustomerField.PHONE to ValidationError.PHONE_INVALID, CustomerField.ADDRESS to ValidationError.ADDRESS_TOO_LONG),
            edit.state.value.errors,
        )
        assertEquals(emptyList<Any>(), customers.customers.value)
        assertFalse(edit.state.value.closed)
    }

    @Test
    fun `SA-02 a customer is loaded and changed`() {
        customers.customers.value = listOf(shop)

        val edit = viewModel(shop.meta.id)
        assertEquals(CustomerForm("Hofladen Brixen", true, "0472 123456", "Domplatz 1, Brixen", ""), edit.state.value.form)

        edit.type { copy(address = "Dom 2") }
        edit.save()

        assertEquals("Dom 2", customers.customers.value.single().address)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-02 LF-23 a customer is made inactive and active again in the form, not in the list`() {
        customers.customers.value = listOf(shop)

        val edit = viewModel(shop.meta.id)
        edit.type { copy(active = false) }
        edit.save()
        assertFalse(customers.customers.value.single().active)

        val again = viewModel(shop.meta.id)
        assertFalse(again.state.value.form.active)
        again.type { copy(active = true) }
        again.save()
        assertTrue(customers.customers.value.single().active)
    }

    @Test
    fun `SA-13 LF-13 deleting is in the form and asks first, and the sales keep their reference`() {
        customers.customers.value = listOf(shop)
        val edit = viewModel(shop.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.dismissDelete()
        assertEquals(1, customers.customers.value.size)

        edit.requestDelete()
        edit.confirmDelete()

        assertEquals(listOf(shop.meta.id), customers.deleted)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-02 a customer that no longer exists closes the screen`() {
        assertTrue(viewModel(UUID(0, 99)).state.value.closed)
    }
}
