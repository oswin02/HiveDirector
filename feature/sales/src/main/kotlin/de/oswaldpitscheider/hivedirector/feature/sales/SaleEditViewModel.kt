package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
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

/** One line of the form (SA-03): a quantity of a product from a batch at a price; the texts are as typed. */
data class SaleLineForm(
    val productId: UUID? = null,
    val batchId: UUID? = null,
    /** Jars for a product with a jar size, kilograms for loose honey. */
    val quantity: String = "",
    val price: String = "",
    val vat: String = "",
    /** The price was typed or comes from a saved sale; a change of the customer does not replace it (SA-04). */
    val priceTyped: Boolean = false,
)

/** The form fields as typed or picked (SA-03). */
data class SaleForm(
    val date: LocalDate,
    val customerId: UUID? = null,
    val notes: String = "",
    val lines: List<SaleLineForm> = listOf(SaleLineForm()),
)

enum class SaleField { DATE, CUSTOMER, LINES }

enum class LineField { PRODUCT, BATCH, QUANTITY, PRICE, VAT }

/** SA-03: a product to choose for a line; [jarGrams] is null for loose honey. */
data class ProductOption(val id: UUID, val name: String, val jarGrams: Int?)

/** SA-03: a batch to choose for a line. */
data class BatchOption(val id: UUID, val code: String, val honeyType: String?)

data class SaleEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val loading: Boolean = false,
    val form: SaleForm,
    val errors: Map<SaleField, ValidationError> = emptyMap(),
    /** The problems of each line by its index. */
    val lineErrors: Map<Int, Map<LineField, ValidationError>> = emptyMap(),
    /** The active products by name. */
    val products: List<ProductOption> = emptyList(),
    /** The active customers by name. */
    val customers: List<Pair<UUID, String>> = emptyList(),
    /** The batches, the newest first. */
    val batches: List<BatchOption> = emptyList(),
    /** The total of the lines that can be read, in cents (SA-03). */
    val totalCents: Long = 0,
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the sale no longer exists. */
    val closed: Boolean = false,
)

/** A price as it is typed into a form. */
fun formatPrice(cents: Int): String = formatEuroInput(cents)

/** Records a sale when [id] is null, otherwise edits or deletes it (SA-03, SA-04). */
@HiltViewModel(assistedFactory = SaleEditViewModel.Factory::class)
class SaleEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val sales: SaleRepository,
    private val products: ProductRepository,
    private val customers: CustomerRepository,
    private val harvest: HarvestRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): SaleEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(SaleEditState(isNew = id == null, today = today, form = SaleForm(date = today), loading = id != null))
    val state: StateFlow<SaleEditState> = _state.asStateFlow()

    /** Every live product, also an inactive one a saved line still names. */
    private var allProducts: Map<UUID, Product> = emptyMap()
    private var retailers: Set<UUID> = emptySet()

    init {
        viewModelScope.launch {
            val all = products.observeAll().first()
            allProducts = all.associateBy { it.meta.id }
            val people = customers.observeAll().first()
            retailers = people.filter { it.retailer }.map { it.meta.id }.toSet()
            _state.update {
                it.copy(
                    products = all.filter { p -> p.active }.map { p -> ProductOption(p.meta.id, p.name, p.jarGrams) },
                    customers = people.filter { c -> c.active }.map { c -> c.meta.id to c.name },
                    batches = harvest.observeBatches().first().map { b -> BatchOption(b.meta.id, b.code, b.honeyType) },
                )
            }
            if (id != null) {
                val saved = sales.observe(id).first()
                _state.update { if (saved == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = saved.toForm()).withTotal() }
            }
        }
    }

    fun update(form: SaleForm) = _state.update { state ->
        var next = form
        // SA-04: another customer may mean another price; a price typed by hand stays.
        if (form.customerId != state.form.customerId) {
            next = form.copy(lines = form.lines.map { line -> if (line.priceTyped) line else line.withSuggestedPrice(form.customerId) })
        }
        state.copy(form = next, errors = emptyMap(), lineErrors = emptyMap()).withTotal()
    }

    /** SA-04: the price of the product is suggested, the retailer price for a retailer customer. */
    fun chooseProduct(index: Int, productId: UUID) = _state.update { state ->
        val lines = state.form.lines.mapIndexed { i, line ->
            if (i == index) line.copy(productId = productId).let { if (it.priceTyped) it else it.withSuggestedPrice(state.form.customerId) } else line
        }
        state.copy(form = state.form.copy(lines = lines), errors = emptyMap(), lineErrors = emptyMap()).withTotal()
    }

    fun setPrice(index: Int, price: String) = _state.update { state ->
        val lines = state.form.lines.mapIndexed { i, line -> if (i == index) line.copy(price = price, priceTyped = true) else line }
        state.copy(form = state.form.copy(lines = lines), errors = emptyMap(), lineErrors = emptyMap()).withTotal()
    }

    fun addLine() = _state.update { it.copy(form = it.form.copy(lines = it.form.lines + SaleLineForm())).withTotal() }

    /** One line always stays. */
    fun removeLine(index: Int) = _state.update { state ->
        if (state.form.lines.size <= 1) state else state.copy(form = state.form.copy(lines = state.form.lines.filterIndexed { i, _ -> i != index }), lineErrors = emptyMap()).withTotal()
    }

    fun save() {
        val form = _state.value.form
        val errors = linkedMapOf<SaleField, ValidationError>()
        val lineErrors = linkedMapOf<Int, Map<LineField, ValidationError>>()
        if (form.date.isAfter(today)) errors[SaleField.DATE] = ValidationError.DATE_IN_FUTURE
        val lines = form.lines.mapIndexed { index, line ->
            val (input, problems) = line.toInput()
            if (problems.isNotEmpty()) lineErrors[index] = problems
            input
        }
        if (errors.isNotEmpty() || lineErrors.isNotEmpty()) {
            _state.update { it.copy(errors = errors, lineErrors = lineErrors) }
            return
        }
        viewModelScope.launch {
            val sale = SaleInput(form.date, form.customerId, form.notes)
            val result = if (id == null) sales.create(sale, lines) else sales.update(id, sale, lines)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), lineErrors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            sales.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    private fun SaleLineForm.withSuggestedPrice(customerId: UUID?): SaleLineForm {
        val product = productId?.let(allProducts::get) ?: return this
        val cents = if (customerId != null && customerId in retailers) product.retailerPriceCents ?: product.consumerPriceCents else product.consumerPriceCents
        return copy(price = formatPrice(cents))
    }

    /** The line as input and what is wrong with it, by field (SA-03). */
    private fun SaleLineForm.toInput(): Pair<SaleLineInput, Map<LineField, ValidationError>> {
        val problems = linkedMapOf<LineField, ValidationError>()
        val product = productId?.let(allProducts::get)
        // Without a product the quantity is read as jars, so its problems show all the same.
        val loose = product != null && product.jarGrams == null
        val quantity = parseStockQuantity(quantity, if (loose) StockUnit.KG else StockUnit.PIECE)
        if (quantity is Validated.Invalid) problems[LineField.QUANTITY] = quantity.errors.first()
        val unitPrice = parseEuroCents(price, allowZero = true)
        if (unitPrice is Validated.Invalid) problems[LineField.PRICE] = unitPrice.errors.first()
        val rate = parseVatPermille(vat)
        if (rate is Validated.Invalid) problems[LineField.VAT] = rate.errors.first()
        val milli = (quantity as? Validated.Valid)?.value
        val input = SaleLineInput(
            productId = productId,
            batchId = batchId,
            jars = if (loose) null else milli?.div(1000),
            grams = if (loose) milli else null,
            unitPriceCents = (unitPrice as? Validated.Valid)?.value ?: 0,
            vatPermille = (rate as? Validated.Valid)?.value,
        )
        (input.toEntity(RecordMeta.FORM_CHECK, RecordMeta.FORM_CHECK.id, product) as? Validated.Invalid)?.errors?.forEach { error ->
            when (error) {
                ValidationError.SALE_LINE_PRODUCT_MISSING -> problems[LineField.PRODUCT] = error
                ValidationError.SALE_LINE_BATCH_MISSING -> problems[LineField.BATCH] = error
                else -> Unit
            }
        }
        return input to problems
    }

    /** The total of the lines that can be read; a line that cannot be read counts nothing. */
    private fun SaleEditState.withTotal(): SaleEditState {
        val total = form.lines.sumOf { line ->
            val (input, problems) = line.toInput()
            if (problems.keys.any { it == LineField.QUANTITY || it == LineField.PRICE }) 0L else lineCents(input)
        }
        return copy(totalCents = total)
    }

    private fun lineCents(input: SaleLineInput): Long {
        val line = de.oswaldpitscheider.hivedirector.core.model.SaleLine(
            RecordMeta.FORM_CHECK, RecordMeta.FORM_CHECK.id, input.productId ?: RecordMeta.FORM_CHECK.id, input.batchId ?: RecordMeta.FORM_CHECK.id,
            null, input.jars, input.grams, input.unitPriceCents, input.vatPermille,
        )
        return de.oswaldpitscheider.hivedirector.core.model.calculation.SaleTotals.lineCents(line).toLong()
    }
}

private fun ValidationError.field(): SaleField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> SaleField.DATE
    ValidationError.CUSTOMER_NOT_FOUND -> SaleField.CUSTOMER
    ValidationError.PRODUCT_NOT_FOUND, ValidationError.BATCH_NOT_FOUND, ValidationError.SALE_EMPTY -> SaleField.LINES
    else -> null
}

private fun SaleWithLines.toForm() = SaleForm(
    date = sale.date,
    customerId = sale.customerId,
    notes = sale.notes.orEmpty(),
    lines = lines.map { line ->
        SaleLineForm(
            productId = line.productId,
            batchId = line.batchId,
            quantity = if (line.jars != null) line.jars.toString() else formatMilli(line.grams ?: 0),
            price = formatPrice(line.unitPriceCents),
            vat = line.vatPermille?.let(::formatPercent).orEmpty(),
            priceTyped = true,
        )
    }.ifEmpty { listOf(SaleLineForm()) },
)
