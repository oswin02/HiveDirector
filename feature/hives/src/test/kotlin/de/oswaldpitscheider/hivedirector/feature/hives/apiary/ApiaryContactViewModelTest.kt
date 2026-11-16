package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.contact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AC-07, AC-12: the contact on the page of an apiary.
class ApiaryContactViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiaries = FakeApiaryRepository()
    private val contacts = FakeContactRepository(apiaries.apiaries)
    private val anna = contact("Anna Huber", "+39 0471 123456")

    @Test
    fun `AC-07 the page of an apiary shows the name and number of its contact`() {
        contacts.contacts.value = listOf(anna)
        val linde = apiary("Linde", contactId = anna.meta.id)
        apiaries.apiaries.value = listOf(linde)

        val viewModel = ApiaryContactViewModel(linde.meta.id, apiaries, contacts)

        assertEquals(ApiaryContactInfo(anna.meta.id, "Anna Huber", "+39 0471 123456"), viewModel.contact.value)
    }

    @Test
    fun `AC-12 an apiary without contact, or whose contact was deleted, shows no contact`() {
        val linde = apiary("Linde", contactId = anna.meta.id)
        val bach = apiary("Bach")
        apiaries.apiaries.value = listOf(linde, bach)

        assertNull(ApiaryContactViewModel(linde.meta.id, apiaries, contacts).contact.value)
        assertNull(ApiaryContactViewModel(bach.meta.id, apiaries, contacts).contact.value)
    }
}
