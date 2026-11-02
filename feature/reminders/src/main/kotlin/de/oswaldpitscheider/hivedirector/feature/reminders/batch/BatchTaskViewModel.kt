package de.oswaldpitscheider.hivedirector.feature.reminders.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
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

data class BatchTaskForm(val title: String = "", val dueDate: LocalDate, val personId: UUID? = null, val notes: String = "")

data class BatchTaskState(
    val form: BatchTaskForm,
    val count: Int,
    val error: ValidationError? = null,
    val people: List<Person> = emptyList(),
    /** How many tasks were created; null until saved (WA-10). */
    val saved: Int? = null,
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** WA-10: one form, one task per colony in [colonyIds] with the same title, due date and person. */
@HiltViewModel(assistedFactory = BatchTaskViewModel.Factory::class)
class BatchTaskViewModel @AssistedInject constructor(
    @Assisted private val colonyIds: List<UUID>,
    private val tasks: TaskRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    private val selection: ColonySelection,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyIds: List<UUID>): BatchTaskViewModel
    }

    private val _state = MutableStateFlow(BatchTaskState(BatchTaskForm(dueDate = clock.now().atZone(zones.zone()).toLocalDate()), colonyIds.size))
    val state: StateFlow<BatchTaskState> = _state.asStateFlow()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch {
            val me = settings.myPerson.first()
            _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
        }
    }

    fun update(form: BatchTaskForm) = _state.update { it.copy(form = form, error = null) }

    /** The first colony checks the values; only then are the others saved. */
    fun save() {
        val form = _state.value.form
        viewModelScope.launch {
            var saved = 0
            for (colonyId in colonyIds) {
                val input = TaskInput(colonyId = colonyId, dueDate = form.dueDate, title = form.title, notes = form.notes, personId = form.personId)
                when (val result = tasks.create(input)) {
                    is WriteResult.Rejected -> {
                        _state.update { it.copy(error = result.errors.first()) }
                        return@launch
                    }
                    is WriteResult.Saved -> saved++
                    WriteResult.NotFound -> Unit
                }
            }
            selection.clear()
            _state.update { it.copy(saved = saved) }
        }
    }
}
