package de.oswaldpitscheider.hivedirector.feature.reminders.task

import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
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

data class TaskForm(
    val title: String = "",
    val dueDate: LocalDate,
    val colonyId: UUID? = null,
    val notes: String = "",
    /** WA-03: the apiary the task is about; never together with [colonyId]. */
    val apiaryId: UUID? = null,
    /** WA-03: the person in charge, or null for anyone. */
    val personId: UUID? = null,
)

/** Fields that can show an error message. */
enum class TaskField { TITLE, COLONY }

data class TaskEditState(
    val isNew: Boolean,
    val form: TaskForm,
    val loading: Boolean = false,
    /** "No colony" first, then the colonies by name. */
    val colonies: List<Pair<UUID?, String?>> = listOf(null to ""),
    /** WA-03: "No apiary" first, then the apiaries in natural order. */
    val apiaries: List<Pair<UUID?, String>> = listOf(null to ""),
    /** Everyone, in natural order; [persons] are the ones offered. */
    val people: List<Person> = emptyList(),
    val errors: Map<TaskField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the task no longer exists. */
    val closed: Boolean = false,
) {
    /** WA-02: "Anyone" first, then the active people and the task's own person. */
    val persons: List<Pair<UUID?, String>>
        get() = PersonChoices.options(people, form.personId)
}

/**
 * Creates a task when [id] is null, about [subject] if given (RM-20, WA-22), otherwise edits it. The done
 * state is not part of the form; it changes only in the due overview (RM-21).
 */
@HiltViewModel(assistedFactory = TaskEditViewModel.Factory::class)
class TaskEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    @Assisted subject: TaskSubject?,
    private val tasks: TaskRepository,
    colonies: ColonyRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?, subject: TaskSubject?): TaskEditViewModel
    }

    private val _state = MutableStateFlow(
        TaskEditState(
            isNew = id == null,
            form = TaskForm(
                dueDate = clock.now().atZone(zones.zone()).toLocalDate(),
                colonyId = (subject as? TaskSubject.Colony)?.id,
                apiaryId = (subject as? TaskSubject.Apiary)?.id,
            ),
            loading = id != null,
        ),
    )
    val state: StateFlow<TaskEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            // LO-07, LO-08: by display name in natural order, colonies without one last.
            val options = colonies.observeAll().first().map { it.meta.id to names[it.meta.id] }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.second })
            _state.update { it.copy(colonies = listOf<Pair<UUID?, String?>>(null to "") + options) }
        }
        viewModelScope.launch {
            val options = apiaries.observeAll().first().map { it.meta.id to it.name }
            _state.update { it.copy(apiaries = listOf<Pair<UUID?, String>>(null to "") + options) }
        }
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        if (id == null) {
            // WA-02: a new task is given to the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val task = tasks.observe(id).first()
                _state.update {
                    if (task == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = task.toForm())
                }
            }
        }
    }

    fun update(form: TaskForm) = _state.update { it.copy(form = form) }

    /** WA-03: a task names a colony or an apiary, so picking one clears the other. */
    fun pickColony(colonyId: UUID?) = _state.update { it.copy(form = it.form.copy(colonyId = colonyId, apiaryId = if (colonyId != null) null else it.form.apiaryId)) }

    fun pickApiary(apiaryId: UUID?) = _state.update { it.copy(form = it.form.copy(apiaryId = apiaryId, colonyId = if (apiaryId != null) null else it.form.colonyId)) }

    fun save() {
        val form = _state.value.form
        val input = TaskInput(
            colonyId = form.colonyId, dueDate = form.dueDate, title = form.title, notes = form.notes,
            apiaryId = form.apiaryId, personId = form.personId,
        )
        viewModelScope.launch {
            val result = if (id == null) tasks.create(input) else tasks.update(id, input)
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
            tasks.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Task.toForm() =
    TaskForm(title = title, dueDate = dueDate, colonyId = colonyId, notes = notes.orEmpty(), apiaryId = apiaryId, personId = personId)

private fun Set<ValidationError>.toFieldErrors(): Map<TaskField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): TaskField? = when (this) {
    ValidationError.TITLE_MISSING -> TaskField.TITLE
    ValidationError.COLONY_NOT_FOUND, ValidationError.COLONY_AND_APIARY -> TaskField.COLONY
    else -> null
}
