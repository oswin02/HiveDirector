package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form of combs and boxes as entered (CB-02, CB-04). */
data class CombChangeForm(
    val date: LocalDate,
    val changes: CombChanges = CombChanges.NONE,
    val droneBroodCut: Boolean = false,
    val personId: UUID? = null,
    val notes: String = "",
    /** CB-04: create the task to cut drone brood, in [remindDays] days. */
    val remind: Boolean = true,
    val remindDays: String = CombChangeInput.DEFAULT_REMIND_DAYS.toString(),
)

/** Parts of the form that can show an error. */
enum class CombChangeField { DATE, CHANGES, REMIND_DAYS }

data class CombChangeEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: CombChangeForm,
    val loading: Boolean = false,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    val errors: Map<CombChangeField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the record no longer exists. */
    val closed: Boolean = false,
    val people: List<Person> = emptyList(),
) {
    /** WA-02: "nobody" first, then the active people and the record's own person. */
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)

    /** CB-04: a new record with a drone frame hung in or drone brood cut offers the task to cut drone brood. */
    val offersReminder: Boolean get() = isNew && (form.changes.droneFrames > 0 || form.droneBroodCut)
}

/** CB-02 to CB-05: records combs and boxes of [colonyId] when [id] is null, otherwise edits the record. */
@HiltViewModel(assistedFactory = CombChangeEditViewModel.Factory::class)
class CombChangeEditViewModel @AssistedInject constructor(
    @Assisted("colonyId") private val colonyId: UUID,
    @Assisted("id") private val id: UUID?,
    private val changes: CombChangeRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("colonyId") colonyId: UUID, @Assisted("id") id: UUID?): CombChangeEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(CombChangeEditState(isNew = id == null, today = today, form = CombChangeForm(date = today), loading = id != null))
    val state: StateFlow<CombChangeEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            colonies.observeDisplayNames().first()[colonyId].let { name -> _state.update { it.copy(colonyName = name) } }
        }
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        if (id == null) {
            // WA-02: a new record gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val record = changes.observe(id).first()
                _state.update { if (record == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = record.toForm()) }
            }
        }
    }

    fun update(form: CombChangeForm) = _state.update { it.copy(form = form) }

    /** Saves the record; a new one with the reminder on (CB-04) gets the task [taskTitle]. */
    fun save(taskTitle: String) {
        val state = _state.value
        val form = state.form
        val days = form.remindDays.trim().toIntOrNull()
        val remind = state.offersReminder && form.remind
        if (remind && (days == null || days !in CombChangeInput.REMIND_DAYS)) {
            _state.update { it.copy(errors = mapOf(CombChangeField.REMIND_DAYS to ValidationError.REMINDER_DAYS_OUT_OF_RANGE)) }
            return
        }
        val input = CombChangeInput(colonyId, form.date, form.changes, form.droneBroodCut, form.personId, form.notes)
        val task = if (remind && days != null) TaskInput(colonyId = colonyId, dueDate = form.date.plusDays(days.toLong()), title = taskTitle) else null
        viewModelScope.launch {
            val result = if (id == null) changes.create(input, task) else changes.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = true)
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            changes.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun CombChange.toForm() = CombChangeForm(date = date, changes = changes, droneBroodCut = droneBroodCut, personId = personId, notes = notes.orEmpty())

private fun Set<ValidationError>.toFieldErrors(): Map<CombChangeField, ValidationError> =
    associateBy { if (it == ValidationError.DATE_IN_FUTURE) CombChangeField.DATE else CombChangeField.CHANGES }
