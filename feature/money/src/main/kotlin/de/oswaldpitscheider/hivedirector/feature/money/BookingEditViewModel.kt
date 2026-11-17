package de.oswaldpitscheider.hivedirector.feature.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.ReceiptsModel
import de.oswaldpitscheider.hivedirector.core.model.attachment.ReceiptsState
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.VatAmounts
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ExpenseStock
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseEuroCents
import de.oswaldpitscheider.hivedirector.core.model.validation.parseStockQuantity
import de.oswaldpitscheider.hivedirector.core.model.validation.parseVatPermille
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuroInput
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import de.oswaldpitscheider.hivedirector.core.ui.format.formatPercent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked (MO-01). The amount, the rate and the quantity are text. */
data class BookingForm(
    val type: BookingType = BookingType.EXPENSE,
    val date: LocalDate,
    val category: BookingCategory? = null,
    val subcategoryId: UUID? = null,
    val amount: String = "",
    val vat: String = "",
    val description: String = "",
    val notes: String = "",
    /** MO-08: the stock item an expense of material, feed or treatment bought, and how much. */
    val stockItemId: UUID? = null,
    val stockQuantity: String = "",
)

enum class BookingField { DATE, CATEGORY, SUBCATEGORY, AMOUNT, VAT, DESCRIPTION, STOCK_ITEM, STOCK_QUANTITY }

/** MO-08: an item to choose for the stock of an expense. */
data class StockOption(val id: UUID, val name: String, val unit: StockUnit)

data class BookingEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val loading: Boolean = false,
    val form: BookingForm,
    val errors: Map<BookingField, ValidationError> = emptyMap(),
    /** The own subcategories of the chosen category (MO-03). */
    val subcategories: List<BookingSubcategory> = emptyList(),
    /** MO-08: only an expense of material, feed or treatment can book into the stock. */
    val canBookStock: Boolean = false,
    val stockItems: List<StockOption> = emptyList(),
    /** MO-04: net and VAT of the amount, shown while a rate and a valid amount are typed. */
    val parts: VatAmounts? = null,
    /** MO-04: the last rate used in the category, offered while the rate field is empty. */
    val suggestedVatPermille: Int? = null,
    /** MO-05: the receipts of the booking. */
    val receipts: ReceiptsState = ReceiptsState(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the booking no longer exists. */
    val closed: Boolean = false,
)

/** Records a booking when [id] is null, otherwise edits or deletes it (MO-01 to MO-04, MO-08). */
@HiltViewModel(assistedFactory = BookingEditViewModel.Factory::class)
class BookingEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val bookings: BookingRepository,
    private val stock: StockRepository,
    private val adder: AttachmentAdder,
    attachments: AttachmentRepository,
    files: AttachmentFiles,
    sync: SyncService,
    captured: CapturedPhotos,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): BookingEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(BookingEditState(isNew = id == null, today = today, form = BookingForm(date = today), loading = id != null))
    val state: StateFlow<BookingEditState> = _state.asStateFlow()

    /** MO-05: the receipts of the booking, up to five; kept as pending while the booking is new. */
    private val receipts = ReceiptsModel(
        scope = viewModelScope,
        ownerId = id,
        max = Attachment.MAX_RECEIPTS_PER_BOOKING,
        observe = attachments::observeBookingReceipts,
        add = adder::addBookingReceipt,
        remove = adder::remove,
        files = files,
        sync = sync,
        captured = captured,
    )

    /** Whether the screen waits with closing until the hint about receipts without a sync folder was read (AT-07). */
    private var closeAfterHint = false

    private var subcategories: List<BookingSubcategory> = emptyList()
    private var items: List<StockOption> = emptyList()
    private var kinds: Map<UUID, StockKind> = emptyMap()
    private var lastVat: Map<BookingCategory, Int> = emptyMap()
    private var activeItems: Set<UUID> = emptySet()

    init {
        viewModelScope.launch { receipts.state.collect { r -> _state.update { it.copy(receipts = r) } } }
        viewModelScope.launch {
            val all = bookings.observeAll().first()
            // The list is newest first; the first one with a rate of a category is the last rate used.
            lastVat = all.filter { it.vatPermille != null }.groupBy { it.category }.mapValues { (_, list) -> list.first().vatPermille!! }
            subcategories = bookings.observeSubcategories().first()
            val summaries = stock.observeSummaries().first()
            items = summaries.map { StockOption(it.item.meta.id, it.item.name, it.item.unit) }
            kinds = summaries.associate { it.item.meta.id to it.item.kind }
            activeItems = summaries.filter { it.item.active }.map { it.item.meta.id }.toSet()
            if (id == null) {
                refresh(_state.value.form)
            } else {
                val booking = bookings.observe(id).first()
                if (booking == null) {
                    _state.update { it.copy(loading = false, closed = true) }
                } else {
                    val bookedStock = bookings.observeStock(id).first()
                    val form = booking.toForm(bookedStock)
                    _state.update { it.copy(loading = false) }
                    refresh(form)
                }
            }
        }
    }


    fun update(form: BookingForm) = refresh(form)

    /** MO-04: takes the last rate used in the category into the field. */
    fun useSuggestedVat() {
        val permille = _state.value.suggestedVatPermille ?: return
        refresh(_state.value.form.copy(vat = formatPercent(permille)))
    }

    fun save() {
        val form = _state.value.form
        val errors = linkedMapOf<BookingField, ValidationError>()
        val amount = parseEuroCents(form.amount)
        if (amount is Validated.Invalid) errors[BookingField.AMOUNT] = amount.errors.first()
        val vat = parseVatPermille(form.vat)
        if (vat is Validated.Invalid) errors[BookingField.VAT] = vat.errors.first()

        val expenseStock = stockOf(form, errors)
        val input = BookingInput(
            type = form.type,
            date = form.date,
            category = form.category,
            subcategoryId = form.subcategoryId,
            // A field that did not parse has its own error; the amount is judged only when it parsed.
            amountCents = (amount as? Validated.Valid)?.value ?: 1,
            vatPermille = (vat as? Validated.Valid)?.value,
            description = form.description,
            notes = form.notes,
        )
        (input.toEntity(RecordMeta.FORM_CHECK, null, today) as? Validated.Invalid)?.errors?.forEach { error ->
            error.field()?.let { field -> errors.putIfAbsent(field, error) }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            val result = if (id == null) bookings.create(input, expenseStock) else bookings.update(id, input, expenseStock)
            // MO-05: the receipts kept for a new booking are attached now that it exists.
            if (result is WriteResult.Saved && id == null) receipts.attachPending(result.value.meta.id)
            closeAfterHint = receipts.state.value.noSyncHint
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = !closeAfterHint)
                }
            }
        }
    }

    /** MO-05: adds receipts to a saved booking, or keeps them until a new one is saved. */
    fun addReceipts(uris: List<String>) = receipts.addAll(uris)

    fun removePendingReceipt(uri: String) = receipts.removePending(uri)

    fun receiptMessageShown() = receipts.messageShown()

    /** AT-07: the hint was read; a booking saved with its first receipts closes now. */
    fun dismissReceiptHint() {
        receipts.dismissHint()
        _state.update { it.copy(closed = closeAfterHint || it.closed) }
    }

    /** AT-08: asks before a receipt is removed. */
    fun requestRemoveReceipt(receiptId: UUID) = receipts.requestRemove(receiptId)

    fun dismissRemoveReceipt() = receipts.dismissRemove()

    fun confirmRemoveReceipt() = receipts.confirmRemove()

    /** The content of a receipt's file, for its thumbnail and the full-screen view. */
    suspend fun receiptBytes(fileKey: String): ByteArray? = receipts.bytes(fileKey)

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            bookings.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** The stock an expense books, with its errors; null when no item and no quantity are given (MO-08). */
    private fun stockOf(form: BookingForm, errors: MutableMap<BookingField, ValidationError>): ExpenseStock? {
        if (!canBookStock(form.type, form.category)) return null
        val itemId = form.stockItemId
        if (itemId == null && form.stockQuantity.isBlank()) return null
        if (itemId == null) {
            errors[BookingField.STOCK_ITEM] = ValidationError.STOCK_ITEM_NOT_FOUND
            return null
        }
        val unit = items.find { it.id == itemId }?.unit ?: run {
            errors[BookingField.STOCK_ITEM] = ValidationError.STOCK_ITEM_NOT_FOUND
            return null
        }
        return when (val quantity = parseStockQuantity(form.stockQuantity, unit)) {
            is Validated.Valid -> ExpenseStock(itemId, quantity.value)
            is Validated.Invalid -> {
                errors[BookingField.STOCK_QUANTITY] = quantity.errors.first()
                null
            }
        }
    }

    /** Keeps the form consistent (MO-02, MO-03, MO-08) and derives what the screen shows from it. */
    private fun refresh(typed: BookingForm) {
        var form = typed
        if (form.category != null && form.category.type != form.type) form = form.copy(category = null)
        if (form.subcategoryId != null && subcategories.none { it.meta.id == form.subcategoryId && it.category == form.category }) {
            form = form.copy(subcategoryId = null)
        }
        val canStock = canBookStock(form.type, form.category)
        if (!canStock) {
            form = form.copy(stockItemId = null, stockQuantity = "")
        } else if (form.stockItemId != null && kinds[form.stockItemId] !in kindsFor(form.category)) {
            form = form.copy(stockItemId = null)
        }
        val amount = (parseEuroCents(form.amount) as? Validated.Valid)?.value
        val vat = (parseVatPermille(form.vat) as? Validated.Valid)?.value
        _state.update {
            it.copy(
                form = form,
                errors = emptyMap(),
                subcategories = subcategories.filter { s -> s.category == form.category },
                canBookStock = canStock,
                // An item the expense booked stays in the list, also when it was marked inactive since.
                stockItems = if (canStock) items.filter { o -> kinds[o.id] in kindsFor(form.category) && (o.id in activeItems || o.id == form.stockItemId) } else emptyList(),
                parts = if (amount != null && vat != null) VatAmounts.of(amount, vat) else null,
                suggestedVatPermille = form.category?.takeIf { form.vat.isBlank() }?.let(lastVat::get),
            )
        }
    }

    private fun canBookStock(type: BookingType, category: BookingCategory?) = type == BookingType.EXPENSE && category in STOCK_CATEGORIES

    private fun kindsFor(category: BookingCategory?): Set<StockKind> = when (category) {
        BookingCategory.MATERIAL -> setOf(StockKind.JARS, StockKind.LIDS, StockKind.LABELS, StockKind.FRAMES, StockKind.OTHER)
        BookingCategory.FEED -> setOf(StockKind.FEED)
        BookingCategory.TREATMENT -> setOf(StockKind.TREATMENT)
        else -> emptySet()
    }

    private companion object {
        val STOCK_CATEGORIES = setOf(BookingCategory.MATERIAL, BookingCategory.FEED, BookingCategory.TREATMENT)
    }
}

private fun ValidationError.field(): BookingField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> BookingField.DATE
    ValidationError.CATEGORY_MISSING, ValidationError.CATEGORY_TYPE_MISMATCH -> BookingField.CATEGORY
    ValidationError.SUBCATEGORY_INVALID -> BookingField.SUBCATEGORY
    ValidationError.AMOUNT_MISSING, ValidationError.AMOUNT_NOT_POSITIVE, ValidationError.AMOUNT_TOO_LARGE -> BookingField.AMOUNT
    ValidationError.VAT_OUT_OF_RANGE -> BookingField.VAT
    ValidationError.DESCRIPTION_TOO_LONG -> BookingField.DESCRIPTION
    ValidationError.STOCK_ITEM_NOT_FOUND, ValidationError.EXPENSE_STOCK_NOT_ALLOWED -> BookingField.STOCK_ITEM
    ValidationError.QUANTITY_NOT_WHOLE, ValidationError.QUANTITY_ZERO -> BookingField.STOCK_QUANTITY
    else -> null
}

private fun Booking.toForm(stock: ExpenseStock?) = BookingForm(
    type = type,
    date = date,
    category = category,
    subcategoryId = subcategoryId,
    amount = formatEuroInput(amountCents),
    vat = vatPermille?.let(::formatPercent).orEmpty(),
    description = description.orEmpty(),
    notes = notes.orEmpty(),
    stockItemId = stock?.itemId,
    stockQuantity = stock?.let { formatMilli(it.quantityMilli) }.orEmpty(),
)
