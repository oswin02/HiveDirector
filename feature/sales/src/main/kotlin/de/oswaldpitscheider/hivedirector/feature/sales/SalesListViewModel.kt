package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

/** SA-07: one row of the sales list. */
data class SaleRow(
    val id: UUID,
    val date: LocalDate,
    /** The name of the customer; null for a sale without customer or with a deleted one (SA-13). */
    val customerName: String?,
    val customerDeleted: Boolean,
    val totalCents: Long,
    val lineCount: Int,
)

data class SalesListState(
    val loading: Boolean = true,
    val month: YearMonth,
    val canGoNext: Boolean = false,
    val customerId: UUID? = null,
    /** All customers by name, for the filter. */
    val customers: List<Pair<UUID, String>> = emptyList(),
    val rows: List<SaleRow> = emptyList(),
    /** The sum of all sales of the month, whatever the filter. */
    val sumCents: Long = 0,
    val any: Boolean = false,
    /** BU-13: the business folder is not connected yet; the sales stay on this phone until it is. */
    val folderMissing: Boolean = false,
)

/** SA-07: the sales of a month with their total and customer, filtered by customer. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SalesListViewModel @Inject constructor(
    sales: SaleRepository,
    customers: CustomerRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val current = YearMonth.from(clock.now().atZone(zones.zone()).toLocalDate())

    private data class Choice(val month: YearMonth, val customerId: UUID? = null)

    private val choice = MutableStateFlow(Choice(current))

    val state: StateFlow<SalesListState> = combine(
        choice,
        choice.flatMapLatest { sales.observeMonth(it.month) },
        customers.observeAll(),
        settings.businessFolder,
    ) { c, month, people, folder ->
        val names = people.associate { it.meta.id to it.name }
        SalesListState(
            loading = false,
            month = c.month,
            canGoNext = c.month.isBefore(current),
            customerId = c.customerId,
            customers = people.map { it.meta.id to it.name },
            rows = month.filter { c.customerId == null || it.sale.customerId == c.customerId }.map {
                val customerId = it.sale.customerId
                SaleRow(it.sale.meta.id, it.sale.date, customerId?.let(names::get), customerId != null && customerId !in names, it.totalCents, it.lines.size)
            },
            sumCents = month.sumOf { it.totalCents },
            any = month.isNotEmpty(),
            folderMissing = folder == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SalesListState(month = current))

    fun previous() = choice.update { it.copy(month = it.month.minusMonths(1)) }

    fun next() = choice.update { if (it.month.isBefore(current)) it.copy(month = it.month.plusMonths(1)) else it }

    fun setCustomer(id: UUID?) = choice.update { it.copy(customerId = id) }
}
