package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed or picked. */
data class HiveForm(
    val number: String = "",
    val name: String = "",
    val apiaryId: UUID? = null,
    val status: HiveStatus = HiveStatus.ACTIVE,
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class HiveField { NUMBER, STATUS }

data class ApiaryOption(val id: UUID, val name: String)

data class HiveEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: HiveForm = HiveForm(),
    /** Apiaries to pick from, by name. */
    val apiaries: List<ApiaryOption> = emptyList(),
    val errors: Map<HiveField, ValidationError> = emptyMap(),
    /** Set when a new hive was saved, so its detail with the QR code can open (HM-14). */
    val createdId: UUID? = null,
    /** The screen should close: saved, or the hive no longer exists. */
    val closed: Boolean = false,
)

/** Creates a hive when [id] is null, otherwise edits it (HM-10–12, HM-16, HM-17). */
@HiltViewModel(assistedFactory = HiveEditViewModel.Factory::class)
class HiveEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): HiveEditViewModel
    }

    private val _state = MutableStateFlow(HiveEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<HiveEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            apiaries.observeAll().collect { list ->
                _state.update { state -> state.copy(apiaries = list.map { ApiaryOption(it.meta.id, it.name) }) }
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val hive = hives.observe(id).first()
                _state.update {
                    if (hive == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = hive.toForm())
                }
            }
        }
    }

    fun update(form: HiveForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        val input = HiveInput(
            number = form.number,
            name = form.name,
            apiaryId = form.apiaryId,
            status = form.status,
            notes = form.notes,
        )
        viewModelScope.launch {
            val result = if (id == null) hives.create(input) else hives.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(
                        errors = emptyMap(),
                        createdId = if (id == null) result.value.meta.id else null,
                        closed = true,
                    )
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }
}

private fun Hive.toForm() = HiveForm(
    number = number.value,
    name = name.orEmpty(),
    apiaryId = apiaryId,
    status = status,
    notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<HiveField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): HiveField? = when (this) {
    ValidationError.HIVE_NUMBER_MISSING,
    ValidationError.HIVE_NUMBER_TOO_LONG,
    ValidationError.HIVE_NUMBER_CONTAINS_PIPE,
    ValidationError.HIVE_NUMBER_TAKEN,
    -> HiveField.NUMBER
    ValidationError.HIVE_OCCUPIED -> HiveField.STATUS
    else -> null
}
