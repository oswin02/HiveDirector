package de.oswaldpitscheider.hivedirector.feature.time

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** TT-01: what an entry is about: nothing, an apiary or a colony. */
sealed interface TimeSubject {
    data object None : TimeSubject

    data class Apiary(val id: UUID) : TimeSubject

    data class Colony(val id: UUID) : TimeSubject
}

/** The form fields as typed or picked (TT-01). */
data class TimeForm(
    val date: LocalDate,
    val hours: String = "",
    val minutes: String = "",
    val activity: ActivityType? = null,
    val subject: TimeSubject = TimeSubject.None,
    val notes: String = "",
    /** TT-01: the person the entry is for. */
    val personId: UUID? = null,
)

enum class TimeField { DATE, DURATION, ACTIVITY }

data class TimeEntryEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: TimeForm,
    val loading: Boolean = false,
    val errors: Map<TimeField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
    /** TT-01: a new entry was saved without a person chosen. */
    val personMissing: Boolean = false,
    val people: List<Person> = emptyList(),
    val subjects: List<Pair<TimeSubject, String>> = emptyList(),
    /** TT-06: the entry belongs to another person than the device's; it is shown, not changed. */
    val readOnly: Boolean = false,
) {
    /** TT-01: the active persons to choose from, id to name. */
    val personOptions: List<Pair<UUID, String>> get() = PersonChoices.of(people, form.personId).map { it.meta.id to it.name }
}

/** Records working time when [id] is null, otherwise edits an entry (TT-01 to TT-03, TT-06). [prefill] comes from the timer. */
@HiltViewModel(assistedFactory = TimeEntryEditViewModel.Factory::class)
class TimeEntryEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    @Assisted prefill: TimerPrefill?,
    private val entries: TimeEntryRepository,
    apiaries: ApiaryRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    private val settings: SettingsRepository,
    private val devices: DeviceIdProvider,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?, prefill: TimerPrefill?): TimeEntryEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        TimeEntryEditState(isNew = id == null, today = today, form = prefill?.toForm(today) ?: TimeForm(date = today), loading = id != null),
    )
    val state: StateFlow<TimeEntryEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val places = apiaries.observeAll().first().map { TimeSubject.Apiary(it.meta.id) as TimeSubject to it.name }
            val colonyNames = colonies.observeDisplayNames().first().entries.sortedBy { it.value }.map { TimeSubject.Colony(it.key) as TimeSubject to it.value }
            _state.update { it.copy(subjects = places + colonyNames) }
        }
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        if (id == null) {
            // TT-01: a new entry gets the person using this device, when there is one.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val entry = entries.observe(id).first()
                val mine = settings.myPerson.first()
                // TT-06, VL-07: the owner's device and the device that made the entry may change it.
                val device = devices.deviceId()
                _state.update {
                    if (entry == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = entry.toForm(), readOnly = entry.personId != mine && entry.createdBy != device)
                }
            }
        }
    }

    fun update(form: TimeForm) = _state.update { if (it.readOnly) it else it.copy(form = form, personMissing = false) }

    fun save() {
        if (_state.value.readOnly) return
        val form = _state.value.form
        viewModelScope.launch {
            val minutes = minutesOf(form)
            val input = TimeEntryInput(form.date, minutes, form.activity, (form.subject as? TimeSubject.Apiary)?.id, (form.subject as? TimeSubject.Colony)?.id, form.notes)
            val result = if (id == null) {
                val person = form.personId
                if (person == null) {
                    _state.update { it.copy(personMissing = true) }
                    return@launch
                }
                entries.create(person, input)
            } else {
                entries.update(id, input)
            }
            when (result) {
                is WriteResult.Saved -> _state.update { it.copy(errors = emptyMap(), closed = true) }
                is WriteResult.Rejected -> _state.update { it.copy(errors = result.errors.mapNotNull { error -> error.field()?.let { f -> f to error } }.toMap()) }
                WriteResult.NotFound -> _state.update { it.copy(closed = true) }
            }
        }
    }

    fun requestDelete() = _state.update { if (it.readOnly) it else it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val entry = id ?: return
        if (_state.value.readOnly) return
        viewModelScope.launch {
            entries.delete(entry)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** Hours and minutes as whole minutes; null when both are empty or one is no number. */
    private fun minutesOf(form: TimeForm): Int? {
        if (form.hours.isBlank() && form.minutes.isBlank()) return null
        val hours = if (form.hours.isBlank()) 0 else form.hours.trim().toIntOrNull() ?: return null
        val minutes = if (form.minutes.isBlank()) 0 else form.minutes.trim().toIntOrNull() ?: return null
        return hours * 60 + minutes
    }

    private fun ValidationError.field(): TimeField? = when (this) {
        ValidationError.DURATION_OUT_OF_RANGE -> TimeField.DURATION
        ValidationError.ACTIVITY_MISSING -> TimeField.ACTIVITY
        ValidationError.DATE_IN_FUTURE -> TimeField.DATE
        else -> null
    }
}

private fun TimerPrefill.toForm(today: LocalDate) = TimeForm(
    date = today,
    hours = minutes?.let { (it / 60).toString() }.orEmpty(),
    minutes = minutes?.let { (it % 60).toString() }.orEmpty(),
    activity = activity,
    subject = apiaryId?.let { TimeSubject.Apiary(it) } ?: TimeSubject.None,
)

private fun TimeEntry.toForm() = TimeForm(
    date = date,
    hours = (durationMinutes / 60).toString(),
    minutes = (durationMinutes % 60).toString(),
    activity = activity,
    subject = apiaryId?.let { TimeSubject.Apiary(it) } ?: colonyId?.let { TimeSubject.Colony(it) } ?: TimeSubject.None,
    notes = notes.orEmpty(),
    personId = personId,
)
