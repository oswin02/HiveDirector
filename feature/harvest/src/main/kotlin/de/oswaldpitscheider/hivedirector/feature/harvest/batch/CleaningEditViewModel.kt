package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestCleaningInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form as typed or ticked (HQ-13). */
data class CleaningForm(
    val date: LocalDate,
    val cleaned: Set<CleaningItem> = emptySet(),
    val checked: Set<CleaningCheck> = emptySet(),
    val agent: String = "",
    val personId: UUID? = null,
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class CleaningField { DATE, ITEMS, AGENT }

data class CleaningEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: CleaningForm,
    val loading: Boolean = false,
    val errors: Map<CleaningField, ValidationError> = emptyMap(),
    /** HQ-14: the agents of earlier cleanings, the latest first. */
    val agents: List<String> = emptyList(),
    val people: List<Person> = emptyList(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** Records a new cleaning when [id] is null, otherwise edits it; [startDate] is the day a cleaning is started for (HQ-13 to HQ-15). */
@HiltViewModel(assistedFactory = CleaningEditViewModel.Factory::class)
class CleaningEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("startDate") startDate: LocalDate?,
    private val cleanings: HarvestCleaningRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("startDate") startDate: LocalDate?): CleaningEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        CleaningEditState(isNew = id == null, today = today, form = CleaningForm(date = startDate ?: today), loading = id != null),
    )
    val state: StateFlow<CleaningEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch { _state.update { it.copy(agents = HoneyQuality.agentsOffered(cleanings.observeAll().first())) } }
        if (id == null) {
            // WA-02: a new cleaning gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val cleaning = cleanings.find(id)
                _state.update { if (cleaning == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = cleaning.toForm()) }
            }
        }
    }

    fun update(form: CleaningForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val form = _state.value.form
        val input = HarvestCleaningInput(form.date, form.cleaned, form.checked, form.agent, form.personId, form.notes)
        viewModelScope.launch {
            val result = if (id == null) cleanings.create(input) else cleanings.update(id, input)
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
            cleanings.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestCleaning.toForm() = CleaningForm(date, cleaned, checked, agent.orEmpty(), personId, notes.orEmpty())

private fun Set<ValidationError>.toFieldErrors(): Map<CleaningField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.DATE_IN_FUTURE -> CleaningField.DATE to error
        ValidationError.CLEANING_EMPTY -> CleaningField.ITEMS to error
        ValidationError.AGENT_INVALID -> CleaningField.AGENT to error
        else -> null
    }
}.toMap()
