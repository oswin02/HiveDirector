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
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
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

/** WA-23: what a task is about; the form shows the one picker of the kind. */
enum class TaskAbout { NOTHING, COLONY, APIARY, CONTAINER }

data class TaskForm(
    /** WA-23: the kind chosen first; the ids of the other kinds stay empty. */
    val about: TaskAbout = TaskAbout.NOTHING,
    val title: String = "",
    val dueDate: LocalDate,
    val colonyId: UUID? = null,
    val notes: String = "",
    /** WA-03: the apiary the task is about; never together with [colonyId]. */
    val apiaryId: UUID? = null,
    /** WA-03: the person in charge, or null for anyone. */
    val personId: UUID? = null,
    /** HV-30: the honey container the task is about; a task names at most one subject. */
    val containerId: UUID? = null,
)

/** Fields that can show an error message. */
enum class TaskField { TITLE, SUBJECT }

data class TaskEditState(
    val isNew: Boolean,
    val form: TaskForm,
    val loading: Boolean = false,
    /** "No colony" first, then the colonies by name. */
    val colonies: List<Pair<UUID?, String?>> = listOf(null to ""),
    /** WA-03: "No apiary" first, then the apiaries in natural order. */
    val apiaries: List<Pair<UUID?, String>> = listOf(null to ""),
    /** HV-30: "No container" first, then the live containers in natural order and the task's own deleted one without a name. */
    val containers: List<Pair<UUID?, String?>> = listOf(null to ""),
    /** Everyone, in natural order; [persons] are the ones offered. */
    val people: List<Person> = emptyList(),
    val errors: Map<TaskField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the task no longer exists. */
    val closed: Boolean = false,
    /** RS-09: the rearing series the task is a step of. */
    val rearingSeriesId: UUID? = null,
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
    private val containers: HarvestContainerRepository,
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
                about = when (subject) {
                    is TaskSubject.Colony -> TaskAbout.COLONY
                    is TaskSubject.Apiary -> TaskAbout.APIARY
                    is TaskSubject.Container -> TaskAbout.CONTAINER
                    null -> TaskAbout.NOTHING
                },
                dueDate = clock.now().atZone(zones.zone()).toLocalDate(),
                colonyId = (subject as? TaskSubject.Colony)?.id,
                apiaryId = (subject as? TaskSubject.Apiary)?.id,
                containerId = (subject as? TaskSubject.Container)?.id,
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
                    if (task == null) it.copy(loading = false, closed = true)
                    else it.copy(loading = false, form = task.toForm(), rearingSeriesId = task.rearingSeriesId)
                }
                offerContainers(task?.containerId)
            }
        } else {
            viewModelScope.launch { offerContainers(null) }
        }
    }

    /** HV-30: the live containers, and [own] without a name when it was deleted. */
    private suspend fun offerContainers(own: UUID?) {
        val live = containers.observeAll().first().map { it.meta.id to it.name }
        val deleted = own?.takeIf { id -> live.none { it.first == id } }?.let { listOf(it to null) }.orEmpty()
        _state.update { it.copy(containers = listOf<Pair<UUID?, String?>>(null to "") + live + deleted) }
    }

    /** WA-23: choose what the task is about; the earlier choice is cleared. */
    fun pickAbout(about: TaskAbout) = _state.update {
        if (about == it.form.about) it else it.copy(
            form = it.form.copy(about = about, colonyId = null, apiaryId = null, containerId = null),
            errors = it.errors - TaskField.SUBJECT,
        )
    }

    fun update(form: TaskForm) = _state.update { it.copy(form = form) }

    /** WA-03, HV-30: a task names at most one of colony, apiary and container, so picking one clears the others. */
    fun pickColony(colonyId: UUID?) = pick(colonyId) { copy(about = TaskAbout.COLONY, colonyId = colonyId) }

    fun pickApiary(apiaryId: UUID?) = pick(apiaryId) { copy(about = TaskAbout.APIARY, apiaryId = apiaryId) }

    fun pickContainer(containerId: UUID?) = pick(containerId) { copy(about = TaskAbout.CONTAINER, containerId = containerId) }

    private fun pick(id: UUID?, set: TaskForm.() -> TaskForm) = _state.update {
        val cleared = if (id != null) it.form.copy(colonyId = null, apiaryId = null, containerId = null) else it.form
        it.copy(form = cleared.set())
    }

    fun save() {
        val form = _state.value.form
        if (form.missingSubject()) {
            _state.update { it.copy(errors = it.errors + (TaskField.SUBJECT to ValidationError.SUBJECT_MISSING)) }
            return
        }
        val input = TaskInput(
            colonyId = form.colonyId, dueDate = form.dueDate, title = form.title, notes = form.notes,
            apiaryId = form.apiaryId, personId = form.personId, containerId = form.containerId,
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

/** WA-23: a kind is chosen but nothing of that kind. */
private fun TaskForm.missingSubject() = when (about) {
    TaskAbout.NOTHING -> false
    TaskAbout.COLONY -> colonyId == null
    TaskAbout.APIARY -> apiaryId == null
    TaskAbout.CONTAINER -> containerId == null
}

private fun Task.toForm() =
    TaskForm(
        about = when {
            colonyId != null -> TaskAbout.COLONY
            apiaryId != null -> TaskAbout.APIARY
            containerId != null -> TaskAbout.CONTAINER
            else -> TaskAbout.NOTHING
        },
        title = title, dueDate = dueDate, colonyId = colonyId, notes = notes.orEmpty(), apiaryId = apiaryId, personId = personId,
        containerId = containerId,
    )

private fun Set<ValidationError>.toFieldErrors(): Map<TaskField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): TaskField? = when (this) {
    ValidationError.TITLE_MISSING -> TaskField.TITLE
    ValidationError.COLONY_NOT_FOUND, ValidationError.TOO_MANY_SUBJECTS -> TaskField.SUBJECT
    else -> null
}
