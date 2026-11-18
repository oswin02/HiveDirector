package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The fields of a product as typed (SA-01); an empty jar size is loose honey sold by the kilogram. */
data class ProductForm(
    val name: String = "",
    val honeyType: String = "",
    val jarGrams: String = "",
    val consumerPrice: String = "",
    val retailerPrice: String = "",
    /** An inactive product is offered no more but stays on the sales. */
    val active: Boolean = true,
)

enum class ProductField { NAME, JAR_SIZE, CONSUMER_PRICE, RETAILER_PRICE }

data class ProductEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ProductForm = ProductForm(),
    val errors: Map<ProductField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the product no longer exists. */
    val closed: Boolean = false,
)

/** SA-01, LF-14: adds a product when [id] is null, otherwise changes, deactivates or deletes it, on a screen of its own. */
@HiltViewModel(assistedFactory = ProductEditViewModel.Factory::class)
class ProductEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val products: ProductRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): ProductEditViewModel
    }

    private val _state = MutableStateFlow(ProductEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<ProductEditState> = _state.asStateFlow()

    private var savedActive = true

    init {
        if (id != null) {
            viewModelScope.launch {
                val product = products.observe(id).first()
                savedActive = product?.active ?: true
                _state.update { if (product == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = product.toForm()) }
            }
        }
    }

    fun update(form: ProductForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val form = _state.value.form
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
            _state.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            val result = if (id == null) products.create(input) else products.update(id, input)
            if (result is WriteResult.Saved && id != null && form.active != savedActive) products.setActive(id, form.active)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.associate { e -> ProductField.NAME to e })
                    else -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            products.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Product.toForm() = ProductForm(
    name = name,
    honeyType = honeyType.orEmpty(),
    jarGrams = jarGrams?.toString().orEmpty(),
    consumerPrice = formatEuroInput(consumerPriceCents),
    retailerPrice = retailerPriceCents?.let(::formatEuroInput).orEmpty(),
    active = active,
)
