package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyStock
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed (SA-10): [amount] is jars, or kilograms when [loose]; it may be negative. */
data class CorrectionForm(
    val date: LocalDate,
    val loose: Boolean = false,
    val jarGrams: String = "",
    val amount: String = "",
    val reason: HoneyCorrectionReason = HoneyCorrectionReason.BREAKAGE,
    val notes: String = "",
)

enum class CorrectionField { DATE, JAR_SIZE, AMOUNT }

data class CorrectionEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: CorrectionForm,
    val loading: Boolean = false,
    val batchCode: String? = null,
    /** The jar sizes the batch has, to choose from. */
    val jarSizes: List<Int> = emptyList(),
    val stock: BatchStock? = null,
    val errors: Map<CorrectionField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/**
 * Records a correction of the honey stock of [batchId] when [id] is null, otherwise edits or deletes it (SA-10). For a new
 * inventory the amount typed is what was counted and the difference to the stock is booked.
 */
@HiltViewModel(assistedFactory = HoneyCorrectionEditViewModel.Factory::class)
class HoneyCorrectionEditViewModel @AssistedInject constructor(
    @Assisted("batchId") private val batchId: UUID,
    @Assisted("id") private val id: UUID?,
    private val honey: HoneyStockRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("batchId") batchId: UUID, @Assisted("id") id: UUID?): HoneyCorrectionEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(CorrectionEditState(isNew = id == null, today = today, form = CorrectionForm(date = today), loading = id != null))
    val state: StateFlow<CorrectionEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val stock = honey.observeBatch(batchId).first()
            val sizes = stock?.jars?.keys?.sorted().orEmpty()
            _state.update {
                it.copy(
                    batchCode = stock?.batch?.code,
                    stock = stock,
                    jarSizes = sizes,
                    form = if (id == null && sizes.size == 1) it.form.copy(jarGrams = sizes.single().toString()) else it.form,
                )
            }
            if (id != null) {
                val saved = honey.observeCorrection(id).first()
                _state.update { if (saved == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = saved.toForm()) }
            }
        }
    }

    fun update(form: CorrectionForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val state = _state.value
        val form = state.form
        val errors = linkedMapOf<CorrectionField, ValidationError>()
        val size = if (form.loose) null else form.jarGrams.trim().toIntOrNull()
        if (!form.loose && (size == null || size <= 0)) errors[CorrectionField.JAR_SIZE] = ValidationError.JAR_SIZE_INVALID
        val typed = if (form.loose) parseSignedGrams(form.amount) else form.amount.trim().toIntOrNull()
        if (typed == null) errors[CorrectionField.AMOUNT] = ValidationError.CORRECTION_AMOUNT_INVALID
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        // An inventory books what is missing (positive) or found (negative): the stock minus what was counted.
        val amount = if (id == null && form.reason == HoneyCorrectionReason.INVENTORY) {
            val onStock = state.stock?.let { HoneyStock.available(it, size) } ?: 0L
            val difference = onStock - typed!!
            if (difference !in Int.MIN_VALUE..Int.MAX_VALUE) {
                _state.update { it.copy(errors = mapOf(CorrectionField.AMOUNT to ValidationError.CORRECTION_AMOUNT_INVALID)) }
                return
            }
            difference.toInt()
        } else {
            typed!!
        }
        val input = HoneyCorrectionInput(
            batchId, form.date, size, if (form.loose) null else amount, if (form.loose) amount else null, form.reason, form.notes,
        )
        viewModelScope.launch {
            val result = if (id == null) honey.create(input) else honey.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            honey.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** Kilograms with up to three decimals, a minus sign allowed, as grams; null when the text is not such a number. */
private fun parseSignedGrams(text: String): Int? {
    val clean = text.trim().replace(',', '.')
    if (!Regex("-?\\d+(\\.\\d{1,3})?").matches(clean)) return null
    return runCatching { BigDecimal(clean).movePointRight(3).intValueExact() }.getOrNull()
}

private fun ValidationError.field(): CorrectionField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> CorrectionField.DATE
    ValidationError.JAR_SIZE_INVALID -> CorrectionField.JAR_SIZE
    ValidationError.CORRECTION_AMOUNT_INVALID -> CorrectionField.AMOUNT
    else -> null
}

private fun HoneyCorrection.toForm(): CorrectionForm {
    val loose = grams
    return CorrectionForm(
        date = date,
        loose = loose != null,
        jarGrams = jarGrams?.toString().orEmpty(),
        amount = if (loose != null) (if (loose < 0) "-" else "") + formatMilli(kotlin.math.abs(loose)) else jars?.toString().orEmpty(),
        reason = reason,
        notes = notes.orEmpty(),
    )
}
