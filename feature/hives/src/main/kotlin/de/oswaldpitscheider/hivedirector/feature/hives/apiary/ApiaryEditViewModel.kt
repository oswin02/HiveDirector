package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import de.oswaldpitscheider.hivedirector.core.model.map.Coordinates
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactField
import de.oswaldpitscheider.hivedirector.feature.hives.contact.ContactForm
import de.oswaldpitscheider.hivedirector.feature.hives.contact.DuplicateWarning
import de.oswaldpitscheider.hivedirector.feature.hives.contact.PhoneContact
import de.oswaldpitscheider.hivedirector.feature.hives.contact.withPhoneContact
import de.oswaldpitscheider.hivedirector.feature.hives.contact.toFieldErrors as toContactErrors
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import de.oswaldpitscheider.hivedirector.core.model.calculation.PositionText
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseDecimal
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed. */
data class ApiaryForm(
    val name: String = "",
    val locationText: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class ApiaryField { NAME, LATITUDE, LONGITUDE }

/** What the beekeeper is told after tapping "Use current position" (AL-02, AL-03). */
enum class PositionMessage { APPROXIMATE, NO_PERMISSION, TIMED_OUT, LOCATION_OFF, COORDINATES_NOT_FOUND }

data class ApiaryEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ApiaryForm = ApiaryForm(),
    val errors: Map<ApiaryField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** AL-03: the phone is looking for a position; the button shows progress and can cancel. */
    val searching: Boolean = false,
    val positionMessage: PositionMessage? = null,
    /** AC-05: the contact of the apiary as chosen; saved only with "Save". */
    val contact: ApiaryContact? = null,
    /** AC-05: the dialog that creates a new contact in the same step. */
    val newContact: NewContactDialog? = null,
    /** AC-05: the live contacts to choose from, by name. */
    val contacts: List<Contact> = emptyList(),
    /** The screen should close: saved, deleted, or the apiary no longer exists. */
    val closed: Boolean = false,
)

/** AC-05: an existing contact, or a new one that is created when the apiary is saved. */
sealed interface ApiaryContact {
    data class Existing(val id: UUID) : ApiaryContact
    data class New(val form: ContactForm) : ApiaryContact
}

/** AC-05, AC-04: the form of a new contact with its problems and the name of a contact with the same number. */
data class NewContactDialog(
    val form: ContactForm = ContactForm(),
    val errors: Map<ContactField, ValidationError> = emptyMap(),
    /** Confirming the number warned about again takes the contact anyway. */
    val warning: DuplicateWarning = DuplicateWarning(),
) {
    val duplicateOf: String? get() = warning.duplicateOf
}

/** Creates an apiary when [id] is null, otherwise edits or deletes it (HM-01–04). */
@HiltViewModel(assistedFactory = ApiaryEditViewModel.Factory::class)
class ApiaryEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("latitude") private val latitude: Double?,
    @Assisted("longitude") private val longitude: Double?,
    private val repository: ApiaryRepository,
    private val position: PositionProvider,
    private val log: ErrorLog,
    private val contacts: ContactRepository,
    private val picked: PickedPosition,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("id") id: UUID?,
            @Assisted("latitude") latitude: Double?,
            @Assisted("longitude") longitude: Double?,
        ): ApiaryEditViewModel
    }

    // AL-05: a shared position fills the coordinates; it is saved only with "Save".
    private val shared = if (latitude != null && longitude != null) latitude to longitude else null

    private val _state = MutableStateFlow(
        ApiaryEditState(isNew = id == null, loading = id != null, form = ApiaryForm().withShared(shared)),
    )
    val state: StateFlow<ApiaryEditState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val apiary = repository.observe(id).first()
                _state.update {
                    if (apiary == null) {
                        it.copy(loading = false, closed = true)
                    } else {
                        it.copy(loading = false, form = apiary.toForm().withShared(shared), contact = apiary.contactId?.let(ApiaryContact::Existing))
                    }
                }
            }
        }
        viewModelScope.launch {
            // AM-02: the position chosen on the map; saved only with "Save".
            picked.position.filterNotNull().collect { point ->
                _state.update {
                    it.copy(form = it.form.copy(latitude = Coordinates.format(point.latitude), longitude = Coordinates.format(point.longitude)), positionMessage = null)
                }
                picked.clear()
            }
        }
        viewModelScope.launch {
            contacts.observeAll().collect { all -> _state.update { it.copy(contacts = all.map { summary -> summary.contact }) } }
        }
    }

    /** AC-05: an existing contact for the apiary. */
    fun chooseContact(contactId: UUID) = _state.update { it.copy(contact = ApiaryContact.Existing(contactId)) }

    /** AC-05: the apiary keeps no contact; the contact itself stays. */
    fun removeContact() = _state.update { it.copy(contact = null) }

    fun startNewContact() = _state.update { it.copy(newContact = NewContactDialog()) }

    fun updateNewContact(form: ContactForm) = _state.update { state ->
        state.copy(newContact = state.newContact?.let { it.copy(form = form, warning = it.warning.afterEdit(form.phone)) })
    }

    /** AC-09: name and number from the phone's contacts fill the new contact. */
    fun takeFromPhoneForNewContact(picked: PhoneContact) {
        val dialog = _state.value.newContact ?: return
        updateNewContact(dialog.form.withPhoneContact(picked))
    }

    fun dismissNewContact() = _state.update { it.copy(newContact = null) }

    /** AC-05: takes the new contact for the apiary when it is valid; AC-04: warns once about a number another contact has. */
    fun confirmNewContact() = _state.update { state ->
        val dialog = state.newContact ?: return@update state
        val errors = dialog.form.errors()
        val warning = dialog.warning.check(dialog.form, state.contacts, except = null)
        when {
            errors.isNotEmpty() -> state.copy(newContact = dialog.copy(errors = errors))
            warning != null -> state.copy(newContact = dialog.copy(errors = emptyMap(), warning = warning))
            else -> state.copy(newContact = null, contact = ApiaryContact.New(dialog.form))
        }
    }

    fun update(form: ApiaryForm) = _state.update { it.copy(form = form) }

    /** AL-04: sets latitude and longitude from the text on the clipboard; anything else changes nothing and says how to copy them. */
    fun pasteCoordinates(text: String?) {
        val point = text?.let(PositionText::pasted)
        _state.update {
            if (point == null) {
                it.copy(positionMessage = PositionMessage.COORDINATES_NOT_FOUND)
            } else {
                it.copy(form = it.form.copy(latitude = point.latitude.let(Coordinates::format), longitude = point.longitude.let(Coordinates::format)), positionMessage = null)
            }
        }
    }

    /** AM-01: where the map opens: at the coordinates of the form, when they are a position. */
    fun chooseOnMap(): GeoPoint? {
        val form = _state.value.form
        val latitude = form.latitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val longitude = form.longitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
        picked.clear()
        return GeoPoint(latitude, longitude).takeIf { latitude in -90.0..90.0 && longitude in -180.0..180.0 }
    }

    private var search: Job? = null

    /** AL-01: sets latitude and longitude from the phone's position; only on this tap, never in the background. */
    fun takePosition() {
        if (search?.isActive == true) return
        _state.update { it.copy(searching = true, positionMessage = null) }
        search = viewModelScope.launch {
            val result = position.current()
            if (result is PositionResult.Found) log.step(Steps.POSITION_TAKEN)
            _state.update {
                when (result) {
                    is PositionResult.Found -> it.copy(
                        searching = false,
                        form = it.form.copy(latitude = result.latitude.let(Coordinates::format), longitude = result.longitude.let(Coordinates::format)),
                        positionMessage = if (result.precise) null else PositionMessage.APPROXIMATE,
                    )
                    PositionResult.NoPermission -> it.copy(searching = false, positionMessage = PositionMessage.NO_PERMISSION)
                    PositionResult.LocationOff -> it.copy(searching = false, positionMessage = PositionMessage.LOCATION_OFF)
                    PositionResult.TimedOut -> it.copy(searching = false, positionMessage = PositionMessage.TIMED_OUT)
                }
            }
        }
    }

    /** AL-03: stops the search; the coordinates stay as they were. */
    fun cancelPosition() {
        search?.cancel()
        search = null
        _state.update { it.copy(searching = false) }
    }

    fun save() {
        val form = _state.value.form
        val latitude = parseDecimal(form.latitude)
        val longitude = parseDecimal(form.longitude)
        val formatErrors = buildMap {
            if (latitude is Validated.Invalid) put(ApiaryField.LATITUDE, ValidationError.NUMBER_INVALID_FORMAT)
            if (longitude is Validated.Invalid) put(ApiaryField.LONGITUDE, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(errors = formatErrors) }
            return
        }
        val contact = _state.value.contact
        val input = ApiaryInput(
            name = form.name,
            locationText = form.locationText,
            latitude = (latitude as Validated.Valid).value,
            longitude = (longitude as Validated.Valid).value,
            notes = form.notes,
            contactId = (contact as? ApiaryContact.Existing)?.id,
        )
        // AC-05: a new contact is created only for an apiary that can be saved.
        val apiaryErrors = input.toEntity(RecordMeta.FORM_CHECK)
        if (apiaryErrors is Validated.Invalid) {
            _state.update { it.copy(errors = apiaryErrors.errors.toFieldErrors(form)) }
            return
        }
        viewModelScope.launch {
            val contactId = when (contact) {
                is ApiaryContact.New -> when (val created = contacts.create(contact.form.toInput())) {
                    is WriteResult.Saved -> created.value.meta.id
                    is WriteResult.Rejected -> {
                        _state.update { it.copy(newContact = NewContactDialog(contact.form, created.errors.toContactErrors())) }
                        return@launch
                    }
                    WriteResult.NotFound -> null
                }
                is ApiaryContact.Existing -> contact.id
                null -> null
            }
            val toSave = input.copy(contactId = contactId)
            val result = if (id == null) repository.create(toSave) else repository.update(id, toSave)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors(form))
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            repository.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** Six decimals are about 10 cm; trailing zeros are left out. */

private fun ApiaryForm.withShared(position: Pair<Double, Double>?) =
    if (position == null) this else copy(latitude = position.first.let(Coordinates::format), longitude = position.second.let(Coordinates::format))

private fun Apiary.toForm() = ApiaryForm(
    name = name,
    locationText = locationText.orEmpty(),
    latitude = latitude?.toString().orEmpty(),
    longitude = longitude?.toString().orEmpty(),
    notes = notes.orEmpty(),
)

/** HM-02: an incomplete pair is shown at the empty field. Errors that belong to no field are not apiary errors. */
private fun Set<ValidationError>.toFieldErrors(form: ApiaryForm): Map<ApiaryField, ValidationError> =
    mapNotNull { error -> error.field(form)?.let { it to error } }.toMap()

private fun ValidationError.field(form: ApiaryForm): ApiaryField? = when (this) {
    ValidationError.NAME_MISSING -> ApiaryField.NAME
    ValidationError.LATITUDE_OUT_OF_RANGE -> ApiaryField.LATITUDE
    ValidationError.LONGITUDE_OUT_OF_RANGE -> ApiaryField.LONGITUDE
    ValidationError.COORDINATES_INCOMPLETE -> if (form.latitude.isBlank()) ApiaryField.LATITUDE else ApiaryField.LONGITUDE
    else -> null
}
