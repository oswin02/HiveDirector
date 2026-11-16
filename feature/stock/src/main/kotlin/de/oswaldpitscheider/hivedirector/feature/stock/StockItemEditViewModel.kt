package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseStockMinimum
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed or picked (ST-01). */
data class StockItemForm(
    val name: String = "",
    val kind: StockKind? = null,
    val unit: StockUnit? = null,
    val minimum: String = "",
    val place: String = "",
    val notes: String = "",
)

enum class StockItemField { NAME, KIND, UNIT, MINIMUM, PLACE }

data class StockItemEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: StockItemForm = StockItemForm(),
    val errors: Map<StockItemField, ValidationError> = emptyMap(),
    val closed: Boolean = false,
)

/** Adds an item when [id] is null, otherwise changes it (ST-01 to ST-03). */
@HiltViewModel(assistedFactory = StockItemEditViewModel.Factory::class)
class StockItemEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val stock: StockRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): StockItemEditViewModel
    }

    private val _state = MutableStateFlow(StockItemEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<StockItemEditState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val item = stock.observeItem(id).first()?.item
                _state.update { if (item == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = item.toForm()) }
            }
        }
    }

    fun update(form: StockItemForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        val minimum = parseStockMinimum(form.minimum, form.unit)
        if (minimum is Validated.Invalid) {
            // The other fields are still checked, so every problem shows at once.
            _state.update { it.copy(errors = (inputOf(form, null).errorsOrEmpty().toFieldErrors() + minimum.errors.toFieldErrors())) }
            return
        }
        val input = inputOf(form, (minimum as Validated.Valid).value)
        viewModelScope.launch {
            val result = if (id == null) stock.createItem(input) else stock.updateItem(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    private fun inputOf(form: StockItemForm, minimumMilli: Int?) =
        StockItemInput(form.name, form.kind, form.unit, minimumMilli, form.place, form.notes)

    private fun StockItemInput.errorsOrEmpty(): Set<ValidationError> =
        (toEntity(de.oswaldpitscheider.hivedirector.core.model.RecordMeta.FORM_CHECK, active = true) as? Validated.Invalid)?.errors.orEmpty()
}

private fun Set<ValidationError>.toFieldErrors(): Map<StockItemField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.NAME_MISSING, ValidationError.NAME_TOO_LONG, ValidationError.STOCK_NAME_TAKEN -> StockItemField.NAME to error
        ValidationError.KIND_MISSING, ValidationError.STOCK_KIND_LOCKED -> StockItemField.KIND to error
        ValidationError.UNIT_MISSING -> StockItemField.UNIT to error
        ValidationError.PLACE_TOO_LONG -> StockItemField.PLACE to error
        ValidationError.AMOUNT_NOT_POSITIVE, ValidationError.QUANTITY_NOT_WHOLE, ValidationError.NUMBER_INVALID_FORMAT,
        ValidationError.NUMBER_TOO_MANY_DECIMALS,
        -> StockItemField.MINIMUM to error
        else -> null
    }
}.toMap()

private fun StockItem.toForm() = StockItemForm(
    name = name,
    kind = kind,
    unit = unit,
    minimum = minimumMilli?.let(::formatStockQuantity).orEmpty(),
    place = place.orEmpty(),
    notes = notes.orEmpty(),
)
