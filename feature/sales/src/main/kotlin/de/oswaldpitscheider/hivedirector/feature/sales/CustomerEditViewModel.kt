package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The fields of a customer as typed (SA-02). */
data class CustomerForm(
    val name: String = "",
    val retailer: Boolean = false,
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    /** An inactive customer is offered no more but stays on the sales. */
    val active: Boolean = true,
)

enum class CustomerField { NAME, PHONE, ADDRESS }

data class CustomerEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: CustomerForm = CustomerForm(),
    val errors: Map<CustomerField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the customer no longer exists. */
    val closed: Boolean = false,
)

/** SA-02, LF-14: adds a customer when [id] is null, otherwise changes, deactivates or deletes it, on a screen of its own. */
@HiltViewModel(assistedFactory = CustomerEditViewModel.Factory::class)
class CustomerEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val customers: CustomerRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): CustomerEditViewModel
    }

    private val _state = MutableStateFlow(CustomerEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<CustomerEditState> = _state.asStateFlow()

    private var savedActive = true

    init {
        if (id != null) {
            viewModelScope.launch {
                val customer = customers.observe(id).first()
                savedActive = customer?.active ?: true
                _state.update { if (customer == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = customer.toForm()) }
            }
        }
    }

    fun update(form: CustomerForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val form = _state.value.form
        val input = CustomerInput(form.name, form.retailer, form.phone, form.address, form.notes)
        viewModelScope.launch {
            val result = if (id == null) customers.create(input) else customers.update(id, input)
            if (result is WriteResult.Saved && id != null && form.active != savedActive) customers.setActive(id, form.active)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap())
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
            customers.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Customer.toForm() = CustomerForm(name, retailer, phone.orEmpty(), address.orEmpty(), notes.orEmpty(), active)

private fun ValidationError.field(): CustomerField? = when (this) {
    ValidationError.NAME_MISSING, ValidationError.NAME_TOO_LONG -> CustomerField.NAME
    ValidationError.PHONE_INVALID -> CustomerField.PHONE
    ValidationError.ADDRESS_TOO_LONG -> CustomerField.ADDRESS
    else -> null
}
