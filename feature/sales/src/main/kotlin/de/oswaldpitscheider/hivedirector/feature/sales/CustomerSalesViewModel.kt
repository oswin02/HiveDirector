package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** SA-11: one line of a sale to the customer. */
data class CustomerSaleLine(
    val saleId: UUID,
    val date: LocalDate,
    val productName: String?,
    val productDeleted: Boolean,
    val batchCode: String?,
    val batchDeleted: Boolean,
    val jars: Int?,
    val grams: Int?,
)

data class CustomerSalesState(
    val loading: Boolean = true,
    /** Null while loading, or when the customer was deleted. */
    val customerName: String? = null,
    val sales: List<CustomerSaleLine> = emptyList(),
)

/** SA-11: the page of a customer with its sales, each line with product and batch. */
@HiltViewModel(assistedFactory = CustomerSalesViewModel.Factory::class)
class CustomerSalesViewModel @AssistedInject constructor(
    @Assisted private val customerId: UUID,
    sales: SaleRepository,
    products: ProductRepository,
    customers: CustomerRepository,
    harvest: HarvestRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(customerId: UUID): CustomerSalesViewModel
    }

    private val _state = MutableStateFlow(CustomerSalesState())
    val state: StateFlow<CustomerSalesState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(sales.observeAll(), products.observeAll(), customers.observeAll(), harvest.observeBatches()) { allSales, productList, customerList, batchList ->
                val productNames = productList.associate { it.meta.id to it.name }
                val codes = batchList.associate { it.meta.id to it.code }
                val lines = allSales.filter { it.sale.customerId == customerId }
                    .sortedByDescending { it.sale.date }
                    .flatMap { entry ->
                        entry.lines.map { line ->
                            CustomerSaleLine(
                                saleId = entry.sale.meta.id,
                                date = entry.sale.date,
                                productName = productNames[line.productId],
                                productDeleted = line.productId !in productNames,
                                batchCode = codes[line.batchId],
                                batchDeleted = line.batchId !in codes,
                                jars = line.jars,
                                grams = line.grams,
                            )
                        }
                    }
                CustomerSalesState(loading = false, customerName = customerList.find { it.meta.id == customerId }?.name, sales = lines)
            }.collect { _state.value = it }
        }
    }
}
