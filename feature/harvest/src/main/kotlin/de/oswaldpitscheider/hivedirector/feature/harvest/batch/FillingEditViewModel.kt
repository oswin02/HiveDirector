package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed (HQ-07). */
data class FillingForm(
    val date: LocalDate,
    val jars: String = "",
    val labelFrom: String = "",
    val labelTo: String = "",
    val jarGrams: String = "",
    val notes: String = "",
    /** ST-06: the stock items the jars, lids and labels come from; chosen by the stock feature through a slot. */
    val items: FillingStockItems = FillingStockItems(null, null, null),
)

/** Fields that can show an error message. */
enum class FillingField { DATE, JARS, LABELS, JAR_SIZE }

/**
 * HQ-07, HQ-08: what the beekeeper is asked before the filling is saved: the label numbers count differently from the
 * jars ([labelCount] is not null), or they are used by fillings of these batches ([overlapping], by code).
 */
data class FillingQuestion(val jars: Int, val labelCount: Int?, val overlapping: List<String>)

data class FillingEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: FillingForm,
    val batchCode: String? = null,
    val loading: Boolean = false,
    val errors: Map<FillingField, ValidationError> = emptyMap(),
    val confirm: FillingQuestion? = null,
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the filling no longer exists. */
    val closed: Boolean = false,
)

/** Records a new filling of the batch [batchId] when [id] is null, otherwise edits it (HQ-07, HQ-08). */
@HiltViewModel(assistedFactory = FillingEditViewModel.Factory::class)
class FillingEditViewModel @AssistedInject constructor(
    @Assisted("batchId") private val batchId: UUID,
    @Assisted("id") private val id: UUID?,
    private val harvest: HarvestRepository,
    private val fillings: HarvestFillingRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("batchId") batchId: UUID, @Assisted("id") id: UUID?): FillingEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(FillingEditState(isNew = id == null, today = today, form = FillingForm(date = today), loading = id != null))
    val state: StateFlow<FillingEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch { harvest.observeBatch(batchId).first()?.let { batch -> _state.update { it.copy(batchCode = batch.code) } } }
        if (id != null) {
            viewModelScope.launch {
                val filling = fillings.observeOfBatch(batchId).first().find { it.meta.id == id }
                _state.update { if (filling == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = filling.toForm()) }
            }
        }
    }

    fun update(form: FillingForm) = _state.update { it.copy(form = form, errors = emptyMap(), confirm = null) }

    /** Saves, unless the label numbers raise a question (HQ-07, HQ-08); [confirm] then saves anyway. */
    fun save() = persist(askFirst = true)

    fun confirm() {
        _state.update { it.copy(confirm = null) }
        persist(askFirst = false)
    }

    fun dismissConfirm() = _state.update { it.copy(confirm = null) }

    private fun persist(askFirst: Boolean) {
        val form = _state.value.form
        val input = HarvestFillingInput(
            batchId, form.date, form.jars, form.labelFrom, form.labelTo, form.jarGrams, form.notes,
            form.items.jarItemId, form.items.lidItemId, form.items.labelItemId,
        )
        viewModelScope.launch {
            if (askFirst) {
                val parsed = input.toEntity(RecordMeta.FORM_CHECK, LocalDate.MAX)
                if (parsed is Validated.Valid) {
                    val filling = parsed.value
                    val others = fillings.observeAll().first()
                    val codes = harvest.observeBatches().first().associate { it.meta.id to it.code }
                    val overlapping = HoneyQuality.labelOverlaps(filling, others.filter { it.meta.id != id }).mapNotNull { codes[it.batchId] }.distinct()
                    val differs = filling.labelCount?.takeIf { it != filling.jars }
                    if (differs != null || overlapping.isNotEmpty()) {
                        _state.update { it.copy(confirm = FillingQuestion(filling.jars, differs, overlapping)) }
                        return@launch
                    }
                }
            }
            val result = if (id == null) fillings.create(input) else fillings.update(id, input)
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
            fillings.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestFilling.toForm() = FillingForm(
    date = date,
    jars = jars.toString(),
    labelFrom = labelFrom?.toString().orEmpty(),
    labelTo = labelTo?.toString().orEmpty(),
    jarGrams = jarGrams?.toString().orEmpty(),
    notes = notes.orEmpty(),
    items = FillingStockItems(jarItemId, lidItemId, labelItemId),
)

private fun Set<ValidationError>.toFieldErrors(): Map<FillingField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.DATE_IN_FUTURE -> FillingField.DATE to error
        ValidationError.JARS_INVALID -> FillingField.JARS to error
        ValidationError.LABEL_NUMBERS_INVALID, ValidationError.LABEL_NUMBERS_INCOMPLETE, ValidationError.LABEL_NUMBERS_ORDER -> FillingField.LABELS to error
        ValidationError.JAR_SIZE_INVALID -> FillingField.JAR_SIZE to error
        else -> null
    }
}.toMap()
