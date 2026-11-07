package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContainerTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** HV-28: a container type with its prefix, label size and the number of containers that have it. */
data class ContainerTypeRow(val id: UUID, val name: String, val prefix: String, val labelSize: LabelSize?, val containers: Int)

/** The dialog for adding ([id] null) or editing a container type. */
data class ContainerTypeForm(
    val id: UUID? = null,
    val name: String = "",
    /** Empty takes the suggestion from the name (HT-14). */
    val prefix: String = "",
    val labelWidth: String = "",
    val labelHeight: String = "",
    val error: ValidationError? = null,
    val prefixError: ValidationError? = null,
    val sizeError: ValidationError? = null,
    /** HV-28: deleting was refused because this many containers have the type. */
    val inUseBy: Int? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class ContainerTypesState(
    val loading: Boolean = true,
    val rows: List<ContainerTypeRow> = emptyList(),
    val form: ContainerTypeForm? = null,
)

/** The container types of the operation: add, edit, delete (HV-28). */
@HiltViewModel
class ContainerTypesViewModel @Inject constructor(
    private val types: ContainerTypeRepository,
    /** HT-13, QR-14: the label page of the settings, for the check that a type's labels fit on A4. */
    private val settings: SettingsRepository,
) : ViewModel() {

    private val form = MutableStateFlow<ContainerTypeForm?>(null)

    val state: StateFlow<ContainerTypesState> = combine(types.observeAll(), types.observeUsage(), form) { list, usage, form ->
        ContainerTypesState(
            loading = false,
            rows = list.map { ContainerTypeRow(it.meta.id, it.name, it.prefix, it.labelSize, usage[it.meta.id] ?: 0) },
            form = form,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContainerTypesState())

    fun startAdd() {
        form.value = ContainerTypeForm()
    }

    fun startEdit(id: UUID) {
        viewModelScope.launch {
            val type = types.observeAll().first().find { it.meta.id == id } ?: return@launch
            form.value = ContainerTypeForm(
                id = type.meta.id, name = type.name, prefix = type.prefix,
                labelWidth = type.labelSize?.widthMm?.toString().orEmpty(), labelHeight = type.labelSize?.heightMm?.toString().orEmpty(),
            )
        }
    }

    fun edit(name: String) = form.update { it?.copy(name = name, error = null, inUseBy = null) }

    fun editPrefix(prefix: String) = form.update { it?.copy(prefix = prefix, prefixError = null) }

    fun editLabelSize(width: String, height: String) = form.update { it?.copy(labelWidth = width, labelHeight = height, sizeError = null) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        viewModelScope.launch {
            val input = ContainerTypeInput(current.name, current.prefix, current.labelWidth, current.labelHeight, settings.labelPage.first())
            val result = if (current.id == null) types.create(input) else types.update(current.id, input)
            when (result) {
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
                is WriteResult.Rejected -> form.update { it?.withErrors(result.errors) }
            }
        }
    }

    /** LF-13: asks first; HV-28: a type that containers have is not asked about, the app says how many have it. */
    fun requestDelete() {
        val id = form.value?.id ?: return
        val count = state.value.rows.find { it.id == id }?.containers ?: 0
        form.update { it?.copy(inUseBy = count.takeIf { n -> n > 0 }, confirmingDelete = count == 0) }
    }

    fun dismissDelete() = form.update { it?.copy(confirmingDelete = false) }

    fun delete() {
        val id = form.value?.id ?: return
        viewModelScope.launch {
            when (types.delete(id)) {
                is WriteResult.Rejected -> form.update { it?.copy(confirmingDelete = false, inUseBy = state.value.rows.find { row -> row.id == id }?.containers) }
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
            }
        }
    }
}

/** The size and prefix errors belong to their fields, every other one to the name. */
private fun ContainerTypeForm.withErrors(errors: Set<ValidationError>): ContainerTypeForm = copy(
    error = errors.firstOrNull { it !in SIZE_ERRORS && it !in PREFIX_ERRORS },
    sizeError = errors.firstOrNull { it in SIZE_ERRORS },
    prefixError = errors.firstOrNull { it in PREFIX_ERRORS },
)

private val SIZE_ERRORS = setOf(
    ValidationError.LABEL_SIZE_INCOMPLETE, ValidationError.LABEL_WIDTH_OUT_OF_RANGE, ValidationError.LABEL_HEIGHT_OUT_OF_RANGE,
    ValidationError.LABELS_DO_NOT_FIT, ValidationError.NUMBER_INVALID_FORMAT,
)

private val PREFIX_ERRORS = setOf(ValidationError.PREFIX_TOO_LONG, ValidationError.PREFIX_INVALID)
