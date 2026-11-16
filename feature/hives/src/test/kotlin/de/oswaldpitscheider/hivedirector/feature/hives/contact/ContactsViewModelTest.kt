package de.oswaldpitscheider.hivedirector.feature.hives.contact

import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.contact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AC-02: the list of contacts with its search.
class ContactsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiaries = FakeApiaryRepository()
    private val contacts = FakeContactRepository(apiaries.apiaries)
    private val viewModel by lazy { ContactsViewModel(contacts) }

    private val anna = contact("Anna Huber", "+39 0471 123456", notes = "Wiese hinter dem Hof")
    private val bert = contact("bert Mair", "0473 98 76 54")
    private val ute = contact("Ute", "333 1112222")

    private fun names() = viewModel.state.value.rows.map { it.name }

    @Test
    fun `AC-02 contacts are listed by name ignoring case, with phone number and number of apiaries`() {
        contacts.contacts.value = listOf(ute, bert, anna)
        apiaries.apiaries.value = listOf(apiary("Linde", contactId = anna.meta.id), apiary("Wiese", contactId = anna.meta.id), apiary("Bach", contactId = bert.meta.id))

        assertEquals(
            listOf(ContactRow(anna.meta.id, "Anna Huber", "+39 0471 123456", 2), ContactRow(bert.meta.id, "bert Mair", "0473 98 76 54", 1), ContactRow(ute.meta.id, "Ute", "333 1112222", 0)),
            viewModel.state.value.rows,
        )
    }

    @Test
    fun `AC-02 the list is searched by name, number and notes, ignoring case, spaces and signs of the number`() {
        contacts.contacts.value = listOf(anna, bert, ute)
        apiaries.apiaries.value = emptyList()

        viewModel.search("MAIR")
        assertEquals(listOf("bert Mair"), names())
        viewModel.search("0473987")
        assertEquals(listOf("bert Mair"), names())
        viewModel.search("0471 12")
        assertEquals(listOf("Anna Huber"), names())
        viewModel.search("hof")
        assertEquals(listOf("Anna Huber"), names())
        viewModel.search(" ")
        assertEquals(listOf("Anna Huber", "bert Mair", "Ute"), names())
    }
}
