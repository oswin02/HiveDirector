package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset

// AC-01, AC-02, AC-06, AC-10, AC-11: contacts of the apiaries in the database.
@RunWith(AndroidJUnit4::class)
class RoomContactRepositoryTest : DatabaseTest() {

    private val contacts by lazy { RoomContactRepository(db, clock, ids, devices) }
    private val apiaries by lazy { RoomApiaryRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private suspend fun contact(name: String, phone: String = "0471 123456"): Contact =
        (contacts.create(ContactInput(name, phone)) as WriteResult.Saved).value

    private suspend fun apiary(name: String, contact: Contact?): Apiary =
        (apiaries.create(ApiaryInput(name, contactId = contact?.meta?.id)) as WriteResult.Saved).value

    @Test
    fun `AC-01 a contact is saved with name, number and notes, and an invalid one is rejected`() = runTest {
        val anna = (contacts.create(ContactInput(" Anna ", " 0471 123456 ", " Wiese ")) as WriteResult.Saved).value

        assertEquals(Contact(anna.meta, "Anna", "0471 123456", "Wiese"), contacts.observe(anna.meta.id).first())
        assertEquals(1, anna.meta.version)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PHONE_MISSING)), contacts.create(ContactInput("Bert", "")))
        assertEquals(1, contacts.observeAll().first().size)
    }

    @Test
    fun `AC-01 an update changes the contact and increases its version`() = runTest {
        val anna = contact("Anna")
        later()

        val changed = (contacts.update(anna.meta.id, ContactInput("Anna Huber", "0471 999")) as WriteResult.Saved).value

        assertEquals(2, changed.meta.version)
        assertEquals("Anna Huber", contacts.observe(anna.meta.id).first()?.name)
    }

    @Test
    fun `AC-02 contacts are listed by name ignoring case, with the number of their live apiaries`() = runTest {
        val bert = contact("bert")
        val anna = contact("Anna")
        val ute = contact("Ute")
        apiary("Linde", anna)
        apiary("Wiese", anna)
        val gone = apiary("Hang", anna)
        apiaries.delete(gone.meta.id)
        apiary("Bach", bert)

        assertEquals(
            listOf(ContactSummary(anna, 2), ContactSummary(bert, 1), ContactSummary(ute, 0)),
            contacts.observeAll().first(),
        )
    }

    @Test
    fun `AC-06 giving a contact a second apiary does not change the first`() = runTest {
        val anna = contact("Anna")
        val linde = apiary("Linde", anna)

        val wiese = apiary("Wiese", anna)

        assertEquals(linde, apiaries.observe(linde.meta.id).first())
        assertEquals(anna.meta.id, wiese.contactId)
        assertEquals(anna, contacts.observe(anna.meta.id).first())
    }

    @Test
    fun `AC-10 deleting a contact keeps its apiaries, which then show no contact`() = runTest {
        val anna = contact("Anna")
        val linde = apiary("Linde", anna)

        assertEquals(WriteResult.Saved(Unit), contacts.delete(anna.meta.id))

        assertNull(contacts.observe(anna.meta.id).first())
        assertEquals(emptyList<ContactSummary>(), contacts.observeAll().first())
        assertEquals(linde, apiaries.observe(linde.meta.id).first())
        assertEquals(WriteResult.NotFound, contacts.delete(anna.meta.id))
    }

    @Test
    fun `AC-11 deleting an apiary does not delete its contact`() = runTest {
        val anna = contact("Anna")
        val linde = apiary("Linde", anna)

        apiaries.delete(linde.meta.id)

        assertEquals(listOf(ContactSummary(anna, 0)), contacts.observeAll().first())
    }

    @Test
    fun `AC-05 the contact of an apiary is changed and removed with its edit`() = runTest {
        val anna = contact("Anna")
        val bert = contact("Bert")
        val linde = apiary("Linde", anna)

        apiaries.update(linde.meta.id, ApiaryInput("Linde", contactId = bert.meta.id))
        assertEquals(bert.meta.id, apiaries.observe(linde.meta.id).first()?.contactId)

        apiaries.update(linde.meta.id, ApiaryInput("Linde", contactId = null))
        assertNull(apiaries.observe(linde.meta.id).first()?.contactId)
    }
}
