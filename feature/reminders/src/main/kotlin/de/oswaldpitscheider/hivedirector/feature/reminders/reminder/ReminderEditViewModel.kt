package de.oswaldpitscheider.hivedirector.feature.reminders.reminder

import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ReminderInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class ReminderForm(
    val title: String = "",
    val dueDate: LocalDate,
    val colonyId: UUID? = null,
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class ReminderField { TITLE, COLONY }

data class ReminderEditState(
    val isNew: Boolean,
    val form: ReminderForm,
    val loading: Boolean = false,
    /** "No colony" first, then the colonies by name. */
    val colonies: List<Pair<UUID?, String?>> = listOf(null to ""),
    val errors: Map<ReminderField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the reminder no longer exists. */
    val closed: Boolean = false,
)

/**
 * Creates a reminder when [id] is null, for [colonyId] if given, otherwise edits it (RM-20). The done
 * state is not part of the form; it changes only in the due overview (RM-21).
 */
@HiltViewModel(assistedFactory = ReminderEditViewModel.Factory::class)
class ReminderEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("colonyId") colonyId: UUID?,
    private val reminders: ReminderRepository,
    colonies: ColonyRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("colonyId") colonyId: UUID?): ReminderEditViewModel
    }

    private val _state = MutableStateFlow(
        ReminderEditState(
            isNew = id == null,
            form = ReminderForm(dueDate = clock.now().atZone(zones.zone()).toLocalDate(), colonyId = colonyId),
            loading = id != null,
        ),
    )
    val state: StateFlow<ReminderEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            // LO-07, LO-08: by display name in natural order, colonies without one last.
            val options = colonies.observeAll().first().map { it.meta.id to names[it.meta.id] }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.second })
            _state.update { it.copy(colonies = listOf<Pair<UUID?, String?>>(null to "") + options) }
        }
        if (id != null) {
            viewModelScope.launch {
                val reminder = reminders.observe(id).first()
                _state.update {
                    if (reminder == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = reminder.toForm())
                }
            }
        }
    }

    fun update(form: ReminderForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        val input = ReminderInput(colonyId = form.colonyId, dueDate = form.dueDate, title = form.title, notes = form.notes)
        viewModelScope.launch {
            val result = if (id == null) reminders.create(input) else reminders.update(id, input)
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
            reminders.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Reminder.toForm() = ReminderForm(title = title, dueDate = dueDate, colonyId = colonyId, notes = notes.orEmpty())

private fun Set<ValidationError>.toFieldErrors(): Map<ReminderField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): ReminderField? = when (this) {
    ValidationError.TITLE_MISSING -> ReminderField.TITLE
    ValidationError.COLONY_NOT_FOUND -> ReminderField.COLONY
    else -> null
}
