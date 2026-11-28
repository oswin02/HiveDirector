package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.contact
import de.oswaldpitscheider.hivedirector.feature.hives.FakePositionProvider
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactField
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactForm
import de.oswaldpitscheider.hivedirector.feature.hives.contact.PhoneContact
import kotlinx.coroutines.CompletableDeferred
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ApiaryEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repository = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private val contacts = FakeContactRepository(repository.apiaries)

    private val position = FakePositionProvider()
    private val log = FakeErrorLog()
    private val picked = PickedPosition()

    private fun newApiary(latitude: Double? = null, longitude: Double? = null) = ApiaryEditViewModel(id = null, latitude = latitude, longitude = longitude, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

    private val saved get() = repository.apiaries.value.orEmpty()

    @Test
    fun `HM-01 a new apiary with a name only is saved and the screen closes`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home"))
        viewModel.save()

        assertEquals(listOf("Home"), saved.map { it.name })
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-01 an apiary without a name is not saved and the name field shows why`() {
        val viewModel = newApiary()

        viewModel.save()

        assertEquals(mapOf(ApiaryField.NAME to ValidationError.NAME_MISSING), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `HM-02 a latitude without longitude is rejected at the longitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46.5"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LONGITUDE to ValidationError.COORDINATES_INCOMPLETE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `HM-02 a longitude without latitude is rejected at the latitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", longitude = "11.3"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.COORDINATES_INCOMPLETE), viewModel.state.value.errors)
    }

    @Test
    fun `HM-04 a latitude outside -90 to 90 is rejected at the latitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "91", longitude = "11"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.LATITUDE_OUT_OF_RANGE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `HM-04 a longitude outside -180 to 180 is rejected at the longitude field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46", longitude = "-181"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LONGITUDE to ValidationError.LONGITUDE_OUT_OF_RANGE), viewModel.state.value.errors)
    }

    @Test
    fun `coordinates with a decimal comma are saved`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "46,4983", longitude = "11,3548"))
        viewModel.save()

        assertEquals(46.4983 to 11.3548, saved.single().let { it.latitude to it.longitude })
    }

    @Test
    fun `a coordinate that is not a number is rejected at its field`() {
        val viewModel = newApiary()

        viewModel.update(ApiaryForm(name = "Home", latitude = "north", longitude = "11"))
        viewModel.save()

        assertEquals(mapOf(ApiaryField.LATITUDE to ValidationError.NUMBER_INVALID_FORMAT), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `an existing apiary is shown in the form and can be changed`() {
        val home = apiary("Home", locationText = "Behind the house").copy(latitude = 46.5, longitude = 11.25)
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        assertEquals(
            ApiaryForm(name = "Home", locationText = "Behind the house", latitude = "46.5", longitude = "11.25"),
            viewModel.state.value.form,
        )
        viewModel.update(viewModel.state.value.form.copy(name = "Garden"))
        viewModel.save()

        assertEquals(listOf("Garden"), saved.map { it.name })
        assertEquals(home.meta.id, saved.single().meta.id)
    }

    @Test
    fun `a missing apiary closes the screen`() {
        val viewModel = ApiaryEditViewModel(id = UUID.randomUUID(), latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-03 deleting asks for confirmation first`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        viewModel.requestDelete()

        assertTrue(viewModel.state.value.confirmingDelete)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `HM-03 a confirmed deletion deletes the apiary and closes the screen`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertEquals(listOf(home.meta.id), repository.deleted)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-03 a cancelled deletion keeps the apiary`() {
        val home = apiary("Home")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        viewModel.requestDelete()
        viewModel.dismissDelete()

        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `AL-01 a tap takes the position and sets latitude and longitude, only then`() {
        val viewModel = newApiary()
        assertEquals(0, position.searches)

        viewModel.takePosition()

        assertEquals(1, position.searches)
        assertEquals("46.7152", viewModel.state.value.form.latitude)
        assertEquals("11.6562", viewModel.state.value.form.longitude)
        assertNull(viewModel.state.value.positionMessage)
        assertFalse(viewModel.state.value.searching)
        assertEquals(listOf("Position taken"), log.steps)
    }

    @Test
    fun `AL-01 the position is rounded to six decimals and the taken position can be saved`() {
        position.result = PositionResult.Found(46.71523456789, 11.65620000001, precise = true)
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Heide"))

        viewModel.takePosition()
        viewModel.save()

        assertEquals("46.715235", viewModel.state.value.form.latitude)
        assertEquals("11.6562", viewModel.state.value.form.longitude)
        assertEquals(46.715235, saved.single().latitude)
        assertEquals(11.6562, saved.single().longitude)
    }

    @Test
    fun `AL-02 with only the approximate location the position is taken and the message says it may be off`() {
        position.result = PositionResult.Found(46.7, 11.6, precise = false)
        val viewModel = newApiary()

        viewModel.takePosition()

        assertEquals("46.7", viewModel.state.value.form.latitude)
        assertEquals(PositionMessage.APPROXIMATE, viewModel.state.value.positionMessage)
    }

    @Test
    fun `AL-02 without the permission nothing is taken, the message says how to allow it, and the coordinates can be typed`() {
        position.result = PositionResult.NoPermission
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Heide", latitude = "46.1"))

        viewModel.takePosition()

        assertEquals(PositionMessage.NO_PERMISSION, viewModel.state.value.positionMessage)
        assertEquals("46.1", viewModel.state.value.form.latitude)
        viewModel.update(viewModel.state.value.form.copy(longitude = "11.2"))
        assertEquals("11.2", viewModel.state.value.form.longitude)
        assertTrue(log.steps.isEmpty())
    }

    @Test
    fun `AL-03 no position in time, or location switched off, shows a message and leaves the coordinates as they were`() {
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Heide", latitude = "46.1", longitude = "11.2"))

        position.result = PositionResult.TimedOut
        viewModel.takePosition()
        assertEquals(PositionMessage.TIMED_OUT, viewModel.state.value.positionMessage)

        position.result = PositionResult.LocationOff
        viewModel.takePosition()
        assertEquals(PositionMessage.LOCATION_OFF, viewModel.state.value.positionMessage)

        assertEquals("46.1", viewModel.state.value.form.latitude)
        assertEquals("11.2", viewModel.state.value.form.longitude)
        assertFalse(viewModel.state.value.searching)
    }

    @Test
    fun `AL-03 while it searches the button shows progress, and the search can be cancelled`() {
        position.gate = CompletableDeferred()
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Heide", latitude = "46.1", longitude = "11.2"))

        viewModel.takePosition()
        assertTrue(viewModel.state.value.searching)

        viewModel.cancelPosition()

        assertFalse(viewModel.state.value.searching)
        assertEquals(1, position.cancelled)
        assertEquals("46.1", viewModel.state.value.form.latitude)
        assertNull(viewModel.state.value.positionMessage)
    }

    @Test
    fun `AL-03 a second tap while searching does not start another search`() {
        position.gate = CompletableDeferred()
        val viewModel = newApiary()

        viewModel.takePosition()
        viewModel.takePosition()

        assertEquals(1, position.searches)
    }

    @Test
    fun `AL-03 an old message is gone when the next search starts`() {
        position.result = PositionResult.TimedOut
        val viewModel = newApiary()
        viewModel.takePosition()
        assertEquals(PositionMessage.TIMED_OUT, viewModel.state.value.positionMessage)

        position.gate = CompletableDeferred()
        viewModel.takePosition()

        assertNull(viewModel.state.value.positionMessage)
    }

    @Test
    fun `AL-04 pasting coordinates sets latitude and longitude`() {
        val viewModel = newApiary()

        viewModel.pasteCoordinates("46,7152; 11,6562")

        assertEquals("46.7152", viewModel.state.value.form.latitude)
        assertEquals("11.6562", viewModel.state.value.form.longitude)
        assertNull(viewModel.state.value.positionMessage)
    }

    @Test
    fun `AL-04 a text without coordinates, an empty clipboard and values out of range change nothing and say how to copy them`() {
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Heide", latitude = "46.1", longitude = "11.2"))

        listOf("hello", null, "91, 11", "46.7152").forEach { clip ->
            viewModel.pasteCoordinates(clip)

            assertEquals(PositionMessage.COORDINATES_NOT_FOUND, viewModel.state.value.positionMessage, "$clip")
            assertEquals("46.1", viewModel.state.value.form.latitude)
            assertEquals("11.2", viewModel.state.value.form.longitude)
        }
    }

    @Test
    fun `AL-04 a successful paste clears an older message`() {
        val viewModel = newApiary()
        viewModel.pasteCoordinates("hello")
        assertEquals(PositionMessage.COORDINATES_NOT_FOUND, viewModel.state.value.positionMessage)

        viewModel.pasteCoordinates("46.7152, 11.6562")

        assertNull(viewModel.state.value.positionMessage)
    }

    @Test
    fun `AL-05 a new apiary opened with a shared position starts with its coordinates and is not saved before Save`() {
        val viewModel = newApiary(latitude = 46.7152, longitude = 11.6562)

        assertEquals("46.7152", viewModel.state.value.form.latitude)
        assertEquals("11.6562", viewModel.state.value.form.longitude)
        assertEquals("", viewModel.state.value.form.name)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `AL-05 an existing apiary opened with a shared position takes the new coordinates and keeps its other values`() {
        val home = apiary("Home", locationText = "By the stream").copy(latitude = 46.0, longitude = 11.0, notes = "Calm")
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = 46.7152, longitude = 11.6562, repository = repository, position = position, log = log, contacts = contacts, picked = picked)

        val form = viewModel.state.value.form

        assertEquals(ApiaryForm("Home", "By the stream", "46.7152", "11.6562", "Calm"), form)
        // Nothing is saved before "Save".
        assertEquals(46.0, repository.apiaries.value.orEmpty().single().latitude)
    }

    @Test
    fun `AC-05 an existing contact is chosen and saved with the apiary only on Save`() {
        val anna = contact("Anna")
        contacts.contacts.value = listOf(anna)
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Linde"))

        viewModel.chooseContact(anna.meta.id)
        assertEquals(ApiaryContact.Existing(anna.meta.id), viewModel.state.value.contact)
        assertTrue(saved.isEmpty())
        viewModel.save()

        assertEquals(anna.meta.id, saved.single().contactId)
    }

    @Test
    fun `AC-05 the contact of an apiary is shown in its edit and the link can be removed`() {
        val anna = contact("Anna")
        contacts.contacts.value = listOf(anna)
        val home = apiary("Home", contactId = anna.meta.id)
        repository.apiaries.value = listOf(home)
        val viewModel = ApiaryEditViewModel(id = home.meta.id, latitude = null, longitude = null, repository = repository, position = position, log = log, contacts = contacts, picked = picked)
        assertEquals(ApiaryContact.Existing(anna.meta.id), viewModel.state.value.contact)

        viewModel.removeContact()
        viewModel.save()

        assertNull(saved.single().contactId)
        assertEquals(listOf(anna), contacts.contacts.value)
    }

    @Test
    fun `AC-05 a new contact is created in the same step and saved together with the apiary on Save`() {
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Linde"))

        viewModel.startNewContact()
        viewModel.updateNewContact(ContactForm(name = "Anna", phone = "0471 123456"))
        viewModel.confirmNewContact()
        assertNull(viewModel.state.value.newContact)
        assertEquals(ApiaryContact.New(ContactForm(name = "Anna", phone = "0471 123456")), viewModel.state.value.contact)
        assertTrue(contacts.contacts.value.isEmpty())

        viewModel.save()

        val anna = contacts.contacts.value.single()
        assertEquals("Anna", anna.name)
        assertEquals(anna.meta.id, saved.single().contactId)
    }

    @Test
    fun `AC-05 AC-01 a new contact without number stays in its dialog with the reason`() {
        val viewModel = newApiary()

        viewModel.startNewContact()
        viewModel.updateNewContact(ContactForm(name = "Anna"))
        viewModel.confirmNewContact()

        assertEquals(mapOf(ContactField.PHONE to ValidationError.PHONE_MISSING), viewModel.state.value.newContact?.errors)
        assertNull(viewModel.state.value.contact)
    }

    @Test
    fun `AC-05 an apiary that cannot be saved saves its new contact neither`() {
        val viewModel = newApiary()
        viewModel.startNewContact()
        viewModel.updateNewContact(ContactForm(name = "Anna", phone = "0471 123456"))
        viewModel.confirmNewContact()

        viewModel.save()

        assertEquals(mapOf(ApiaryField.NAME to ValidationError.NAME_MISSING), viewModel.state.value.errors)
        assertTrue(contacts.contacts.value.isEmpty())
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `AC-04 AC-09 the new contact of an apiary warns about a number another contact has, and takes name and number from the phone`() {
        contacts.contacts.value = listOf(contact("Anna Huber", "0471 123456"))
        val viewModel = newApiary()
        viewModel.startNewContact()

        viewModel.takeFromPhoneForNewContact(PhoneContact("Bert", "0471/123456"))
        assertEquals(ContactForm("Bert", "0471/123456"), viewModel.state.value.newContact?.form)
        viewModel.confirmNewContact()
        assertEquals("Anna Huber", viewModel.state.value.newContact?.duplicateOf)
        viewModel.confirmNewContact()

        assertEquals(ApiaryContact.New(ContactForm("Bert", "0471/123456")), viewModel.state.value.contact)
    }

    @Test
    fun `AM-01 choosing on the map starts at the coordinates of the form, or without a position`() {
        val viewModel = newApiary()
        assertEquals(null, viewModel.chooseOnMap())

        viewModel.update(ApiaryForm(latitude = "46,5", longitude = "11.25"))
        assertEquals(GeoPoint(46.5, 11.25), viewModel.chooseOnMap())

        viewModel.update(ApiaryForm(latitude = "99", longitude = "11.25"))
        assertEquals(null, viewModel.chooseOnMap())
    }

    @Test
    fun `AM-02 the position chosen on the map fills the coordinates and is saved only with Save`() {
        val viewModel = newApiary()
        viewModel.update(ApiaryForm(name = "Home"))

        picked.pick(GeoPoint(46.71520123, 11.6))

        assertEquals("46.715201", viewModel.state.value.form.latitude)
        assertEquals("11.6", viewModel.state.value.form.longitude)
        assertEquals(null, picked.position.value)
        assertTrue(saved.isEmpty())
    }
}
