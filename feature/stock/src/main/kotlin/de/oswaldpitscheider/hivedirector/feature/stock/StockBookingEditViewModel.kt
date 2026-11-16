package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseStockQuantity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs

/** ST-05: a booking in, one out, or counting the stock, which books the difference as a correction. */
enum class BookingMode { IN, OUT, COUNT }

/** The form fields as typed or picked (ST-05). */
data class StockBookingForm(
    val mode: BookingMode = BookingMode.IN,
    val quantity: String = "",
    val date: LocalDate,
    val reason: StockReason = StockReason.PURCHASE,
    val notes: String = "",
)

enum class BookingField { QUANTITY, DATE }

data class StockBookingEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val loading: Boolean = true,
    /** The item with its stock, shown above the form; its unit decides how the quantity is read. */
    val summary: StockSummary? = null,
    val form: StockBookingForm,
    val errors: Map<BookingField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
) {
    /** Counting is for a new booking only. */
    val canCount: Boolean get() = isNew
}

/** Books on the item [itemId] when [id] is null, otherwise changes or deletes the booking (ST-03, ST-05). */
@HiltViewModel(assistedFactory = StockBookingEditViewModel.Factory::class)
class StockBookingEditViewModel @AssistedInject constructor(
    @Assisted("itemId") private val itemId: UUID,
    @Assisted("id") private val id: UUID?,
    private val stock: StockRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("itemId") itemId: UUID, @Assisted("id") id: UUID?): StockBookingEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(StockBookingEditState(isNew = id == null, today = today, form = StockBookingForm(date = today)))
    val state: StateFlow<StockBookingEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val summary = stock.observeItem(itemId).first()
            val booking = id?.let { stock.observeBooking(it).first() }
            _state.update {
                when {
                    summary == null || (id != null && booking == null) -> it.copy(loading = false, closed = true)
                    booking != null -> it.copy(loading = false, summary = summary, form = booking.toForm())
                    else -> it.copy(loading = false, summary = summary)
                }
            }
        }
    }

    fun update(form: StockBookingForm) = _state.update { it.copy(form = form) }

    /** The direction decides the reason that is suggested: purchase, use or correction. */
    fun setMode(mode: BookingMode) = _state.update {
        it.copy(form = it.form.copy(mode = mode, reason = mode.defaultReason()))
    }

    fun save() {
        val summary = _state.value.summary ?: return
        val form = _state.value.form
        val quantity = parseStockQuantity(form.quantity, summary.item.unit, allowZero = form.mode == BookingMode.COUNT)
        if (quantity is Validated.Invalid) {
            _state.update { it.copy(errors = quantity.errors.toFieldErrors() + dateErrors(form)) }
            return
        }
        val milli = (quantity as Validated.Valid).value
        viewModelScope.launch {
            // Counting books what is missing to the counted stock, at the stock as it is now.
            val signed = when (form.mode) {
                BookingMode.IN -> milli
                BookingMode.OUT -> -milli
                BookingMode.COUNT -> milli - (stock.observeItem(itemId).first()?.levelMilli ?: summary.levelMilli)
            }
            if (signed == 0) {
                _state.update { it.copy(errors = emptyMap(), closed = true) }
                return@launch
            }
            val input = StockBookingInput(itemId, form.date, signed, form.reason, form.notes)
            val result = if (id == null) stock.book(input) else stock.updateBooking(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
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
            stock.deleteBooking(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    private fun dateErrors(form: StockBookingForm): Map<BookingField, ValidationError> =
        if (form.date.isAfter(today)) mapOf(BookingField.DATE to ValidationError.DATE_IN_FUTURE) else emptyMap()
}

private fun BookingMode.defaultReason() = when (this) {
    BookingMode.IN -> StockReason.PURCHASE
    BookingMode.OUT -> StockReason.USE
    BookingMode.COUNT -> StockReason.CORRECTION
}

private fun Set<ValidationError>.toFieldErrors(): Map<BookingField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.DATE_IN_FUTURE -> BookingField.DATE to error
        ValidationError.AMOUNT_MISSING, ValidationError.QUANTITY_ZERO, ValidationError.QUANTITY_NOT_WHOLE,
        ValidationError.NUMBER_INVALID_FORMAT, ValidationError.NUMBER_TOO_MANY_DECIMALS,
        -> BookingField.QUANTITY to error
        else -> null
    }
}.toMap()

private fun StockBooking.toForm() = StockBookingForm(
    mode = if (quantityMilli < 0) BookingMode.OUT else BookingMode.IN,
    quantity = formatStockQuantity(abs(quantityMilli)),
    date = date,
    reason = reason,
    notes = notes.orEmpty(),
)
