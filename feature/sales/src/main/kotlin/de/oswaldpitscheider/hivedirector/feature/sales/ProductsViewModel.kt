package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseEuroCents
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuroInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** The fields of a product as typed (SA-01); an empty jar size is loose honey sold by the kilogram. */
data class ProductForm(
    val name: String = "",
    val honeyType: String = "",
    val jarGrams: String = "",
    val consumerPrice: String = "",
    val retailerPrice: String = "",
)

enum class ProductField { NAME, JAR_SIZE, CONSUMER_PRICE, RETAILER_PRICE }

/** The dialog that adds a product, or changes the one with [id]. */
data class ProductDialog(val id: UUID?, val form: ProductForm, val errors: Map<ProductField, ValidationError> = emptyMap())

data class ProductRow(
    val id: UUID,
    val name: String,
    val honeyType: String?,
    val jarGrams: Int?,
    val consumerPriceCents: Int,
    val retailerPriceCents: Int?,
    val active: Boolean,
)

data class ProductsState(
    val items: List<ProductRow> = emptyList(),
    val editing: ProductDialog? = null,
    val confirmingDelete: UUID? = null,
)

/** SA-01: adds, changes, deactivates and deletes the products honey is sold as. */
@HiltViewModel
class ProductsViewModel @Inject constructor(private val products: ProductRepository) : ViewModel() {

    private data class Dialog(val editing: ProductDialog? = null, val confirmingDelete: UUID? = null)

    private val dialog = MutableStateFlow(Dialog())

    val state: StateFlow<ProductsState> = combine(products.observeAll(), dialog) { list, d ->
        ProductsState(
            items = list.map { ProductRow(it.meta.id, it.name, it.honeyType, it.jarGrams, it.consumerPriceCents, it.retailerPriceCents, it.active) },
            editing = d.editing,
            confirmingDelete = d.confirmingDelete,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProductsState())

    fun startAdding() = dialog.update { Dialog(editing = ProductDialog(null, ProductForm())) }

    fun startEditing(id: UUID) {
        val row = state.value.items.find { it.id == id } ?: return
        dialog.update {
            Dialog(
                editing = ProductDialog(
                    id,
                    ProductForm(
                        name = row.name,
                        honeyType = row.honeyType.orEmpty(),
                        jarGrams = row.jarGrams?.toString().orEmpty(),
                        consumerPrice = formatEuroInput(row.consumerPriceCents),
                        retailerPrice = row.retailerPriceCents?.let(::formatEuroInput).orEmpty(),
                    ),
                ),
            )
        }
    }

    fun update(form: ProductForm) = dialog.update { d -> d.copy(editing = d.editing?.copy(form = form, errors = emptyMap())) }

    fun cancel() = dialog.update { Dialog() }

    fun save() {
        val editing = dialog.value.editing ?: return
        val form = editing.form
        val errors = linkedMapOf<ProductField, ValidationError>()
        val jarGrams = when (val parsed = parseWholeNumber(form.jarGrams)) {
            is Validated.Valid -> parsed.value.also { if (it != null && it < 1) errors[ProductField.JAR_SIZE] = ValidationError.JAR_SIZE_INVALID }
            is Validated.Invalid -> null.also { errors[ProductField.JAR_SIZE] = ValidationError.JAR_SIZE_INVALID }
        }
        val consumer = parseEuroCents(form.consumerPrice, allowZero = true)
        if (consumer is Validated.Invalid) errors[ProductField.CONSUMER_PRICE] = consumer.errors.first()
        val retailer = if (form.retailerPrice.isBlank()) Validated.Valid(null) else parseEuroCents(form.retailerPrice, allowZero = true)
        if (retailer is Validated.Invalid) errors[ProductField.RETAILER_PRICE] = retailer.errors.first()
        val input = ProductInput(form.name, form.honeyType, jarGrams, (consumer as? Validated.Valid)?.value ?: 0, (retailer as? Validated.Valid)?.value)
        (input.toEntity(RecordMeta.FORM_CHECK, active = true) as? Validated.Invalid)?.errors?.forEach { error ->
            if (error == ValidationError.NAME_MISSING || error == ValidationError.NAME_TOO_LONG) errors.putIfAbsent(ProductField.NAME, error)
        }
        if (errors.isNotEmpty()) {
            dialog.update { d -> d.copy(editing = d.editing?.copy(errors = errors)) }
            return
        }
        viewModelScope.launch {
            val result = if (editing.id == null) products.create(input) else products.update(editing.id, input)
            dialog.update { d ->
                when (result) {
                    is WriteResult.Rejected -> d.copy(editing = d.editing?.copy(errors = result.errors.associate { ProductField.NAME to it }))
                    else -> Dialog()
                }
            }
        }
    }

    /** An inactive product is offered no more but stays on the sales. */
    fun setActive(id: UUID, active: Boolean) {
        viewModelScope.launch { products.setActive(id, active) }
    }

    fun requestDelete(id: UUID) = dialog.update { it.copy(confirmingDelete = id) }

    fun dismissDelete() = dialog.update { it.copy(confirmingDelete = null) }

    fun confirmDelete() {
        val id = dialog.value.confirmingDelete ?: return
        viewModelScope.launch {
            products.delete(id)
            dialog.update { it.copy(confirmingDelete = null) }
        }
    }
}
