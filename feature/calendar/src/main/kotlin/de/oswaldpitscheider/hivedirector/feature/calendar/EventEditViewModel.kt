package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/** CA-01: the values of the form. An event names at most one of an apiary and a colony; it has no person and no done state (CA-04). */
data class EventForm(
    val title: String = "",
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val apiaryId: UUID? = null,
    val colonyId: UUID? = null,
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class EventField { TITLE, START_DATE, END_DATE, SUBJECT }

data class EventEditState(
    val isNew: Boolean,
    val form: EventForm,
    val loading: Boolean = false,
    /** The apiaries in the order of the repository. */
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    /** The colonies by display name in natural order, those without a name last (LO-07, LO-08). */
    val colonies: List<Pair<UUID, String?>> = emptyList(),
    val errors: Map<EventField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the event no longer exists. */
    val closed: Boolean = false,
)

/** Creates an event when [id] is null, starting on [day] or else today (CA-02), otherwise edits it. */
@HiltViewModel(assistedFactory = EventEditViewModel.Factory::class)
class EventEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    @Assisted day: LocalDate?,
    private val events: CalendarEventRepository,
    apiaries: ApiaryRepository,
    colonies: ColonyRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?, day: LocalDate?): EventEditViewModel
    }

    private val _state = MutableStateFlow(
        EventEditState(
            isNew = id == null,
            form = EventForm(startDate = day ?: clock.now().atZone(zones.zone()).toLocalDate()),
            loading = id != null,
        ),
    )
    val state: StateFlow<EventEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val list = apiaries.observeAll().first().map { it.meta.id to it.name }
            _state.update { it.copy(apiaries = list) }
        }
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            val options = colonies.observeAll().first().map { it.meta.id to names[it.meta.id] }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.second })
            _state.update { it.copy(colonies = options) }
        }
        if (id != null) {
            viewModelScope.launch {
                val event = events.observe(id).first()
                _state.update { if (event == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = event.toForm()) }
            }
        }
    }

    fun update(form: EventForm) = _state.update { it.copy(form = form) }

    /** CA-01: an event names at most one of an apiary and a colony, so the later choice replaces the earlier. */
    fun pickApiary(apiaryId: UUID?) = _state.update { it.copy(form = it.form.copy(apiaryId = apiaryId, colonyId = if (apiaryId != null) null else it.form.colonyId)) }

    fun pickColony(colonyId: UUID?) = _state.update { it.copy(form = it.form.copy(colonyId = colonyId, apiaryId = if (colonyId != null) null else it.form.apiaryId)) }

    fun save() {
        val form = _state.value.form
        val input = CalendarEventInput(form.title, form.startDate, form.endDate, form.startTime, form.apiaryId, form.colonyId, form.notes)
        viewModelScope.launch {
            val result = if (id == null) events.create(input) else events.update(id, input)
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
            events.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun CalendarEvent.toForm() = EventForm(title, startDate, endDate, startTime, apiaryId, colonyId, notes.orEmpty())

private fun Set<ValidationError>.toFieldErrors(): Map<EventField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): EventField? = when (this) {
    ValidationError.TITLE_MISSING, ValidationError.EVENT_TITLE_TOO_LONG -> EventField.TITLE
    ValidationError.END_BEFORE_START, ValidationError.EVENT_TOO_LONG -> EventField.END_DATE
    ValidationError.COLONY_NOT_FOUND, ValidationError.TOO_MANY_SUBJECTS -> EventField.SUBJECT
    else -> null
}
