package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.PickedContainer
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestContainers
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class BatchForm(
    val code: String = "",
    val date: LocalDate,
    val extractorName: String = "",
    val honeyType: String = "",
    val notes: String = "",
    /** HV-26: the container of the batch; carried through when the batch is changed. */
    val containerId: UUID? = null,
    /** HV-27: the day the container was emptied; carried through, set by "Container emptied". */
    val emptiedOn: LocalDate? = null,
    /** HQ-01 */
    val qualityClass: QualityClass? = null,
    val qualityMark: Boolean = false,
)

/** Fields that can show an error message. */
enum class BatchField { CODE, DATE }

data class BatchEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: BatchForm,
    val loading: Boolean = false,
    val errors: Map<BatchField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** HV-26: the containers to pick: the free ones, and the one the batch has. */
    val containers: List<HarvestContainer> = emptyList(),
    /** A new batch was saved; its detail opens in place of the form. */
    val created: UUID? = null,
    /** The batch was deleted with its entries (HV-08). */
    val deleted: Boolean = false,
    /** The screen should close: saved, deleted, or the batch no longer exists. */
    val closed: Boolean = false,
)

/** Creates a batch when [id] is null, otherwise edits it (HV-01, HV-02, HV-08, HV-11). */
@HiltViewModel(assistedFactory = BatchEditViewModel.Factory::class)
class BatchEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("containerId") startContainerId: UUID?,
    private val harvest: HarvestRepository,
    containers: HarvestContainerRepository,
    private val picked: PickedContainer,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("containerId") containerId: UUID?): BatchEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(BatchEditState(isNew = id == null, today = today, form = BatchForm(date = today, containerId = startContainerId), loading = id != null))
    val state: StateFlow<BatchEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(containers.observeAll(), harvest.observeBatches()) { all, batches -> HarvestContainers.offered(all, batches, id) }.collect { offered -> _state.update { it.copy(containers = offered) } }
        }
        // QR-45: the container a scan picked; an old pick is not taken.
        picked.clear()
        viewModelScope.launch {
            picked.container.filterNotNull().collect { containerId ->
                _state.update { it.copy(form = it.form.copy(containerId = containerId)) }
                picked.clear()
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val batch = harvest.observeBatch(id).first()
                _state.update { if (batch == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = batch.toForm()) }
            }
        }
    }

    fun update(form: BatchForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        val input = HarvestBatchInput(
            form.code, form.date, form.extractorName, form.honeyType, form.notes, form.containerId, form.emptiedOn, form.qualityClass, form.qualityMark,
        )
        viewModelScope.launch {
            val result = if (id == null) harvest.createBatch(input) else harvest.updateBatch(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> if (id == null) it.copy(errors = emptyMap(), created = result.value.meta.id) else it.copy(errors = emptyMap(), closed = true)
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
            harvest.deleteBatch(id)
            _state.update { it.copy(confirmingDelete = false, deleted = true, closed = true) }
        }
    }
}

private fun HarvestBatch.toForm() =
    BatchForm(
        code = code, date = date, extractorName = extractorName.orEmpty(), honeyType = honeyType.orEmpty(), notes = notes.orEmpty(),
        containerId = containerId, emptiedOn = emptiedOn, qualityClass = qualityClass, qualityMark = qualityMark,
    )

private fun Set<ValidationError>.toFieldErrors(): Map<BatchField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): BatchField? = when (this) {
    ValidationError.BATCH_CODE_MISSING, ValidationError.BATCH_CODE_TAKEN -> BatchField.CODE
    ValidationError.DATE_IN_FUTURE -> BatchField.DATE
    else -> null
}
