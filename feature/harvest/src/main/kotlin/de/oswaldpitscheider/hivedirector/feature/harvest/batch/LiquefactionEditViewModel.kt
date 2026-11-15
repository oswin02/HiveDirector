package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestLiquefactionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed (HQ-09). */
data class LiquefactionForm(
    val date: LocalDate,
    val honeyCelsius: String = "",
    val device: String = "",
    val deviceCelsius: String = "",
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class LiquefactionField { DATE, HONEY, DEVICE }

data class LiquefactionEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: LiquefactionForm,
    val batchCode: String? = null,
    val loading: Boolean = false,
    val errors: Map<LiquefactionField, ValidationError> = emptyMap(),
    /** HQ-09: the devices of earlier re-liquefyings, the latest first, each once. */
    val devices: List<String> = emptyList(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
) {
    /** HQ-09: the typed temperature of the honey is above the limit of the Pflichtenheft. */
    val aboveLimit: Boolean get() = form.honeyCelsius.trim().toIntOrNull()?.let(HoneyQuality::aboveHeatLimit) ?: false
}

/** Records a new re-liquefying of the batch [batchId] when [id] is null, otherwise edits it (HQ-09). */
@HiltViewModel(assistedFactory = LiquefactionEditViewModel.Factory::class)
class LiquefactionEditViewModel @AssistedInject constructor(
    @Assisted("batchId") private val batchId: UUID,
    @Assisted("id") private val id: UUID?,
    private val harvest: HarvestRepository,
    private val liquefactions: HarvestLiquefactionRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("batchId") batchId: UUID, @Assisted("id") id: UUID?): LiquefactionEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(LiquefactionEditState(isNew = id == null, today = today, form = LiquefactionForm(date = today), loading = id != null))
    val state: StateFlow<LiquefactionEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch { harvest.observeBatch(batchId).first()?.let { batch -> _state.update { it.copy(batchCode = batch.code) } } }
        viewModelScope.launch {
            val all = liquefactions.observeAll().first()
            val devices = all.sortedByDescending { it.date }.mapNotNull { it.device }.distinctBy { it.lowercase() }
            _state.update { it.copy(devices = devices) }
        }
        if (id != null) {
            viewModelScope.launch {
                val liquefaction = liquefactions.observeOfBatch(batchId).first().find { it.meta.id == id }
                _state.update { if (liquefaction == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = liquefaction.toForm()) }
            }
        }
    }

    fun update(form: LiquefactionForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val form = _state.value.form
        val input = HarvestLiquefactionInput(batchId, form.date, form.honeyCelsius, form.device, form.deviceCelsius, form.notes)
        viewModelScope.launch {
            val result = if (id == null) liquefactions.create(input) else liquefactions.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors(form))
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
            liquefactions.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestLiquefaction.toForm() = LiquefactionForm(
    date = date,
    honeyCelsius = honeyCelsius.toString(),
    device = device.orEmpty(),
    deviceCelsius = deviceCelsius?.toString().orEmpty(),
    notes = notes.orEmpty(),
)

/** A wrong temperature is attributed to its field by checking each again. */
private fun Set<ValidationError>.toFieldErrors(form: LiquefactionForm): Map<LiquefactionField, ValidationError> {
    val range = 20..100
    val result = linkedMapOf<LiquefactionField, ValidationError>()
    if (ValidationError.DATE_IN_FUTURE in this) result[LiquefactionField.DATE] = ValidationError.DATE_IN_FUTURE
    if (ValidationError.TEMPERATURE_OUT_OF_RANGE in this) {
        if (form.honeyCelsius.trim().toIntOrNull()?.let { it in range } != true) result[LiquefactionField.HONEY] = ValidationError.TEMPERATURE_OUT_OF_RANGE
        if (form.deviceCelsius.isNotBlank() && form.deviceCelsius.trim().toIntOrNull()?.let { it in range } != true) {
            result[LiquefactionField.DEVICE] = ValidationError.TEMPERATURE_OUT_OF_RANGE
        }
    }
    return result
}
