package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.calculation.TripSuggestions
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked (VL-02). Start and destination are an apiary, home or free text. */
data class TripForm(
    val date: LocalDate,
    val vehicleId: UUID? = null,
    val distance: String = "",
    val startKm: String = "",
    val endKm: String = "",
    val fromApiaryId: UUID? = null,
    val fromText: String = "",
    val toApiaryId: UUID? = null,
    val toText: String = "",
    val purpose: String = "",
    /** VL-02: the person the trip is for. */
    val personId: UUID? = null,
    /** VL-10 */
    val fromHome: Boolean = false,
    val toHome: Boolean = false,
) {
    /** What the choice of the start shows: an apiary, [HOME_PLACE] or neither. */
    val fromChoice: UUID? get() = if (fromHome) HOME_PLACE else fromApiaryId
    val toChoice: UUID? get() = if (toHome) HOME_PLACE else toApiaryId

    fun chooseFrom(choice: UUID?) = copy(fromHome = choice == HOME_PLACE, fromApiaryId = choice.takeUnless { it == HOME_PLACE })
    fun chooseTo(choice: UUID?) = copy(toHome = choice == HOME_PLACE, toApiaryId = choice.takeUnless { it == HOME_PLACE })
}

/** VL-10: stands for "Home" among the apiaries of the choice; it is never stored. */
val HOME_PLACE: UUID = UUID(0, 0)

enum class TripField { DATE, VEHICLE, DISTANCE, READINGS }

data class TripEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: TripForm,
    val loading: Boolean = false,
    val errors: Map<TripField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
    /** VL-02: a new trip was saved without a person chosen. */
    val personMissing: Boolean = false,
    val people: List<Person> = emptyList(),
    val vehicles: List<Pair<UUID, String>> = emptyList(),
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    /** VL-05 */
    val purposes: List<String> = emptyList(),
    /** VL-07: the trip belongs to another person than the device's; it is shown, not changed. */
    val readOnly: Boolean = false,
) {
    /** VL-02: the active persons to choose from, id to name. */
    val personOptions: List<Pair<UUID, String>> get() = PersonChoices.of(people, form.personId).map { it.meta.id to it.name }
}

/** Records a trip when [id] is null, otherwise edits it (VL-02 to VL-05, VL-07). */
@HiltViewModel(assistedFactory = TripEditViewModel.Factory::class)
class TripEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val trips: TripRepository,
    vehicles: VehicleRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
    private val settings: SettingsRepository,
    private val devices: DeviceIdProvider,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): TripEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(TripEditState(isNew = id == null, today = today, form = TripForm(date = today), loading = id != null))
    val state: StateFlow<TripEditState> = _state.asStateFlow()

    /** All trips, for the start reading of a vehicle. */
    private var known: List<Trip> = emptyList()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch {
            known = trips.observeAll().first()
            val all = vehicles.observeAll().first()
            val entry = id?.let { trips.observe(it).first() }
            val keep = entry?.vehicleId
            _state.update {
                it.copy(
                    vehicles = all.filter { v -> v.active || v.meta.id == keep }.map { v -> v.meta.id to v.name },
                    apiaries = apiaries.observeAll().first().map { a -> a.meta.id to a.name },
                    purposes = TripSuggestions.purposes(known),
                )
            }
            if (id == null) {
                // VL-02: a new trip gets the person using this device, when there is one.
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            } else {
                val mine = settings.myPerson.first()
                // TT-06, VL-07: the owner's device and the device that made the entry may change it.
                val device = devices.deviceId()
                _state.update {
                    if (entry == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = entry.toForm(), readOnly = entry.personId != mine && entry.createdBy != device)
                }
            }
        }
    }

    fun update(form: TripForm) = _state.update { if (it.readOnly) it else it.copy(form = form, personMissing = false) }

    /** VL-04: the start reading is suggested from the latest trip of the vehicle, unless one is typed already. */
    fun chooseVehicle(vehicle: UUID?) {
        _state.update { s ->
            if (s.readOnly) return@update s
            val suggested = vehicle?.let { TripSuggestions.startReading(known, it) }
            val start = if (s.form.startKm.isBlank() && suggested != null) suggested.toString() else s.form.startKm
            s.copy(form = s.form.copy(vehicleId = vehicle, startKm = start))
        }
    }

    fun save() {
        if (_state.value.readOnly) return
        val form = _state.value.form
        viewModelScope.launch {
            val input = TripInput(
                date = form.date,
                vehicleId = form.vehicleId,
                distanceKm = numberOf(form.distance),
                startKm = numberOf(form.startKm),
                endKm = numberOf(form.endKm),
                fromApiaryId = form.fromApiaryId,
                fromText = form.fromText,
                toApiaryId = form.toApiaryId,
                toText = form.toText,
                purpose = form.purpose,
                fromHome = form.fromHome,
                toHome = form.toHome,
            )
            val result = if (id == null) {
                val person = form.personId
                if (person == null) {
                    _state.update { it.copy(personMissing = true) }
                    return@launch
                }
                trips.create(person, input)
            } else {
                trips.update(id, input)
            }
            when (result) {
                is WriteResult.Saved -> _state.update { it.copy(errors = emptyMap(), closed = true) }
                is WriteResult.Rejected -> _state.update { it.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap()) }
                WriteResult.NotFound -> _state.update { it.copy(closed = true) }
            }
        }
    }

    fun requestDelete() = _state.update { if (it.readOnly) it else it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val trip = id ?: return
        if (_state.value.readOnly) return
        viewModelScope.launch {
            trips.delete(trip)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** A whole number, or null when the field is empty; text that is no number counts as empty too. */
    private fun numberOf(text: String): Int? = text.trim().toIntOrNull()

    private fun ValidationError.field(): TripField? = when (this) {
        ValidationError.DATE_IN_FUTURE -> TripField.DATE
        ValidationError.VEHICLE_MISSING -> TripField.VEHICLE
        ValidationError.DISTANCE_INVALID -> TripField.DISTANCE
        ValidationError.READINGS_INCOMPLETE, ValidationError.END_BEFORE_START -> TripField.READINGS
        else -> null
    }
}

private fun Trip.toForm() = TripForm(
    date = date,
    vehicleId = vehicleId,
    distance = distanceKm.toString(),
    startKm = startKm?.toString().orEmpty(),
    endKm = endKm?.toString().orEmpty(),
    fromApiaryId = fromApiaryId,
    fromText = fromText.orEmpty(),
    toApiaryId = toApiaryId,
    toText = toText.orEmpty(),
    purpose = purpose.orEmpty(),
    personId = personId,
    fromHome = fromHome,
    toHome = toHome,
)
