package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

data class CustomerRow(val id: UUID, val name: String, val retailer: Boolean, val phone: String?, val address: String?, val active: Boolean)

data class CustomersState(
    val loading: Boolean = true,
    val query: String = "",
    val rows: List<CustomerRow> = emptyList(),
    /** Whether the operation has any customer, so an empty search can be told from an empty list. */
    val any: Boolean = false,
)

/** SA-02: the customers by name, searched by name, phone and address; a tap opens a customer on its own screen (LF-14, LF-23). */
@HiltViewModel
class CustomersViewModel @Inject constructor(customers: CustomerRepository) : ViewModel() {

    private val query = MutableStateFlow("")

    val state: StateFlow<CustomersState> = combine(customers.observeAll(), query) { list, q ->
        val text = q.trim().lowercase()
        CustomersState(
            loading = false,
            query = q,
            rows = list
                .filter { text.isEmpty() || text in it.name.lowercase() || text in it.phone.orEmpty().lowercase() || text in it.address.orEmpty().lowercase() }
                .map { CustomerRow(it.meta.id, it.name, it.retailer, it.phone, it.address, it.active) },
            any = list.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CustomersState())

    fun search(text: String) {
        query.value = text
    }
}
