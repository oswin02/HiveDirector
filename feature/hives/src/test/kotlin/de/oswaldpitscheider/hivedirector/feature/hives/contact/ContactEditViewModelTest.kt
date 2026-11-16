package de.oswaldpitscheider.hivedirector.feature.hives.contact

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.contact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AC-01, AC-04, AC-09: creating and changing a contact.
class ContactEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val contacts = FakeContactRepository()
    private fun edit(id: java.util.UUID? = null) = ContactEditViewModel(id, contacts)

    @Test
    fun `AC-01 a new contact with name and number is saved and the screen closes`() {
        val viewModel = edit()

        viewModel.update(ContactForm(name = "Anna", phone = "0471 123456", notes = " Wiese "))
        viewModel.save()

        assertEquals(listOf("Anna" to "Wiese"), contacts.contacts.value.map { it.name to it.notes })
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `AC-01 without name or number nothing is saved and the fields say why`() {
        val viewModel = edit()

        viewModel.update(ContactForm(phone = "12"))
        viewModel.save()

        assertEquals(mapOf(ContactField.NAME to ValidationError.NAME_MISSING, ContactField.PHONE to ValidationError.PHONE_INVALID), viewModel.state.value.errors)
        assertTrue(contacts.contacts.value.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `AC-04 the same number as another contact warns with that contact's name, and saving again saves`() {
        contacts.contacts.value = listOf(contact("Anna Huber", "+39 0471 123456"))
        val viewModel = edit()

        viewModel.update(ContactForm(name = "Bert", phone = "39-0471-123456"))
        viewModel.save()
        assertEquals("Anna Huber", viewModel.state.value.duplicateOf)
        assertEquals(1, contacts.contacts.value.size)

        viewModel.save()
        assertEquals(2, contacts.contacts.value.size)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `AC-04 an existing contact is loaded, changed, and is no duplicate of itself`() {
        val anna = contact("Anna", "0471 123456")
        contacts.contacts.value = listOf(anna)
        val viewModel = edit(anna.meta.id)

        assertEquals(ContactForm("Anna", "0471 123456", ""), viewModel.state.value.form)
        viewModel.update(viewModel.state.value.form.copy(name = "Anna Huber"))
        viewModel.save()

        assertNull(viewModel.state.value.duplicateOf)
        assertEquals("Anna Huber", contacts.contacts.value.single().name)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `AC-09 name and number chosen from the phone's contacts fill the form without saving`() {
        val viewModel = edit()
        viewModel.update(ContactForm(notes = "Wiese"))

        viewModel.takeFromPhone(PhoneContact("Anna Huber", "+39 0471 123456"))

        assertEquals(ContactForm("Anna Huber", "+39 0471 123456", "Wiese"), viewModel.state.value.form)
        assertTrue(contacts.contacts.value.isEmpty())
    }
}
