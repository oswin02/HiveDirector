package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** The fields of a customer as typed (SA-02). */
data class CustomerForm(
    val name: String = "",
    val retailer: Boolean = false,
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
)

enum class CustomerField { NAME, PHONE, ADDRESS }

/** The dialog that adds a customer, or changes the one with [id]. */
data class CustomerDialog(val id: UUID?, val form: CustomerForm, val errors: Map<CustomerField, ValidationError> = emptyMap())

data class CustomerRow(val id: UUID, val name: String, val retailer: Boolean, val phone: String?, val address: String?, val active: Boolean)

data class CustomersState(
    val loading: Boolean = true,
    val query: String = "",
    val rows: List<CustomerRow> = emptyList(),
    /** Whether the operation has any customer, so an empty search can be told from an empty list. */
    val any: Boolean = false,
    val editing: CustomerDialog? = null,
    val confirmingDelete: UUID? = null,
)

/** SA-02: the customers by name, searched by name, phone and address; added, changed, deactivated and deleted. */
@HiltViewModel
class CustomersViewModel @Inject constructor(private val customers: CustomerRepository) : ViewModel() {

    private data class Ui(val query: String = "", val editing: CustomerDialog? = null, val confirmingDelete: UUID? = null)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<CustomersState> = combine(customers.observeAll(), ui) { list, u ->
        val text = u.query.trim().lowercase()
        CustomersState(
            loading = false,
            query = u.query,
            rows = list
                .filter { text.isEmpty() || text in it.name.lowercase() || text in it.phone.orEmpty().lowercase() || text in it.address.orEmpty().lowercase() }
                .map { CustomerRow(it.meta.id, it.name, it.retailer, it.phone, it.address, it.active) },
            any = list.isNotEmpty(),
            editing = u.editing,
            confirmingDelete = u.confirmingDelete,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CustomersState())

    fun search(text: String) = ui.update { it.copy(query = text) }

    fun startAdding() = ui.update { it.copy(editing = CustomerDialog(null, CustomerForm())) }

    fun startEditing(id: UUID) {
        viewModelScope.launch {
            val customer = customers.observe(id).first() ?: return@launch
            ui.update {
                it.copy(editing = CustomerDialog(id, CustomerForm(customer.name, customer.retailer, customer.phone.orEmpty(), customer.address.orEmpty(), customer.notes.orEmpty())))
            }
        }
    }

    fun update(form: CustomerForm) = ui.update { u -> u.copy(editing = u.editing?.copy(form = form, errors = emptyMap())) }

    fun cancel() = ui.update { it.copy(editing = null) }

    fun save() {
        val editing = ui.value.editing ?: return
        val form = editing.form
        val input = CustomerInput(form.name, form.retailer, form.phone, form.address, form.notes)
        viewModelScope.launch {
            val result = if (editing.id == null) customers.create(input) else customers.update(editing.id, input)
            ui.update { u ->
                when (result) {
                    is WriteResult.Rejected -> u.copy(editing = u.editing?.copy(errors = result.errors.mapNotNull { e -> e.field()?.let { f -> f to e } }.toMap()))
                    else -> u.copy(editing = null)
                }
            }
        }
    }

    fun setActive(id: UUID, active: Boolean) {
        viewModelScope.launch { customers.setActive(id, active) }
    }

    fun requestDelete(id: UUID) = ui.update { it.copy(confirmingDelete = id) }

    fun dismissDelete() = ui.update { it.copy(confirmingDelete = null) }

    fun confirmDelete() {
        val id = ui.value.confirmingDelete ?: return
        viewModelScope.launch {
            customers.delete(id)
            ui.update { it.copy(confirmingDelete = null) }
        }
    }
}

private fun ValidationError.field(): CustomerField? = when (this) {
    ValidationError.NAME_MISSING, ValidationError.NAME_TOO_LONG -> CustomerField.NAME
    ValidationError.PHONE_INVALID -> CustomerField.PHONE
    ValidationError.ADDRESS_TOO_LONG -> CustomerField.ADDRESS
    else -> null
}
