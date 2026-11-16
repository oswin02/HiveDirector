package de.oswaldpitscheider.hivedirector.feature.hives.contact

import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.contact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AC-03, AC-10: the page of a contact and deleting it.
class ContactViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiaries = FakeApiaryRepository()
    private val contacts = FakeContactRepository(apiaries.apiaries)
    private val anna = contact("Anna Huber", "0471 123456", notes = "Wiese hinter dem Hof")
    private val viewModel by lazy { ContactViewModel(anna.meta.id, contacts, apiaries) }

    @Test
    fun `AC-03 the page shows name, number, notes and the apiaries of the contact by name`() {
        contacts.contacts.value = listOf(anna)
        val wiese = apiary("Wiese", contactId = anna.meta.id)
        val linde = apiary("Linde", contactId = anna.meta.id)
        apiaries.apiaries.value = listOf(wiese, apiary("Bach"), linde)

        val state = viewModel.state.value
        assertEquals(anna, state.contact)
        assertEquals(listOf(linde.meta.id to "Linde", wiese.meta.id to "Wiese"), state.apiaries.map { it.id to it.name })
    }

    @Test
    fun `AC-10 deleting a contact with apiaries says how many lose their contact, and keeps the apiaries`() {
        contacts.contacts.value = listOf(anna)
        apiaries.apiaries.value = listOf(apiary("Linde", contactId = anna.meta.id), apiary("Wiese", contactId = anna.meta.id))

        viewModel.requestDelete()
        assertEquals(2, viewModel.state.value.confirmingDelete?.apiaries)
        viewModel.confirmDelete()

        assertEquals(listOf(anna.meta.id), contacts.deleted)
        assertEquals(2, apiaries.apiaries.value.orEmpty().size)
        assertTrue(apiaries.deleted.isEmpty())
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `AC-10 a contact without apiaries is deleted after the usual confirmation, and can be kept`() {
        contacts.contacts.value = listOf(anna)
        apiaries.apiaries.value = emptyList()

        viewModel.requestDelete()
        assertEquals(0, viewModel.state.value.confirmingDelete?.apiaries)
        viewModel.dismissDelete()
        assertEquals(null, viewModel.state.value.confirmingDelete)
        assertTrue(contacts.deleted.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `AC-03 the page closes when the contact no longer exists`() {
        apiaries.apiaries.value = emptyList()

        assertTrue(viewModel.state.value.closed)
    }
}
