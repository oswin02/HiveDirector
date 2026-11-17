package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchSaleRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchSalesCsv
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** SA-11: one line of a sale of the batch. */
data class BatchSaleLine(
    val saleId: UUID,
    val date: LocalDate,
    /** Null for a sale without customer or with a deleted one ([customerDeleted]). */
    val customerName: String?,
    val customerDeleted: Boolean,
    val productName: String?,
    val productDeleted: Boolean,
    val jars: Int?,
    val grams: Int?,
    val jarGrams: Int?,
)

/** SA-12: the words of the CSV in the language of the app; [deleted] stands for a product or customer that no longer exists. */
data class CsvLabels(
    val header: List<String>,
    val jars: (Int) -> String,
    val kilos: (String) -> String,
    val deleted: String = "?",
)

/** SA-12: the file to share. */
data class BatchExport(val fileName: String, val csv: String)

data class BatchSalesState(
    val loading: Boolean = true,
    val stock: BatchStock? = null,
    val sales: List<BatchSaleLine> = emptyList(),
    val corrections: List<HoneyCorrection> = emptyList(),
    val export: BatchExport? = null,
    /** SA-08: the fillings of the batch without a jar size, the newest first; they count as jars of unknown size. */
    val unsizedFillings: List<HarvestFilling> = emptyList(),
)

/** SA-11, SA-12: the page of a batch with its stock, its sales and corrections, and the CSV for the authorities. */
@HiltViewModel(assistedFactory = BatchSalesViewModel.Factory::class)
class BatchSalesViewModel @AssistedInject constructor(
    @Assisted private val batchId: UUID,
    private val honey: HoneyStockRepository,
    private val sales: SaleRepository,
    private val products: ProductRepository,
    private val customers: CustomerRepository,
    private val fillings: HarvestFillingRepository,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(batchId: UUID): BatchSalesViewModel
    }

    private val _state = MutableStateFlow(BatchSalesState())
    val state: StateFlow<BatchSalesState> = _state.asStateFlow()

    private var rows: List<BatchSaleRow> = emptyList()

    init {
        viewModelScope.launch {
            combine(
                honey.observeBatch(batchId), honey.observeCorrections(batchId), sales.observeAll(), products.observeAll(), customers.observeAll(),
            ) { stock, corrections, allSales, productList, customerList ->
                val productNames = productList.associate { it.meta.id to it.name }
                val people = customerList.associateBy { it.meta.id }
                val own = allSales.flatMap { entry -> entry.lines.filter { it.batchId == batchId }.map { entry.sale to it } }
                    .sortedWith(compareByDescending<Pair<de.oswaldpitscheider.hivedirector.core.model.Sale, de.oswaldpitscheider.hivedirector.core.model.SaleLine>> { it.first.date })
                rows = own.map { (sale, line) ->
                    val customer = sale.customerId?.let(people::get)
                    BatchSaleRow(sale, line, customer?.name ?: sale.customerId?.let { "" }, customer?.address, productNames[line.productId].orEmpty())
                }
                val lines = own.map { (sale, line) ->
                    val customer = sale.customerId?.let(people::get)
                    BatchSaleLine(
                        saleId = sale.meta.id,
                        date = sale.date,
                        customerName = customer?.name,
                        customerDeleted = sale.customerId != null && customer == null,
                        productName = productNames[line.productId],
                        productDeleted = line.productId !in productNames,
                        jars = line.jars,
                        grams = line.grams,
                        jarGrams = line.jarGrams,
                    )
                }
                BatchSalesState(loading = false, stock = stock, sales = lines, corrections = corrections, export = _state.value.export)
            }.collect { next -> _state.update { next.copy(export = it.export, unsizedFillings = it.unsizedFillings) } }
        }
        viewModelScope.launch {
            fillings.observeOfBatch(batchId).collect { list ->
                _state.update { it.copy(unsizedFillings = list.filter { f -> f.jarGrams == null }.sortedByDescending { f -> f.date }) }
            }
        }
    }

    /** SA-12: the CSV of the sales to customers of this batch, to be shared. */
    fun export(labels: CsvLabels) {
        val code = _state.value.stock?.batch?.code ?: return
        val csvRows = rows.map { row ->
            row.copy(
                customerName = if (row.customerName == "") labels.deleted else row.customerName,
                productName = row.productName.ifEmpty { labels.deleted },
            )
        }
        val csv = BatchSalesCsv.of(labels.header, code, batchId, csvRows, labels.jars, labels.kilos)
        _state.update { it.copy(export = BatchExport("batch-${code.replace(Regex("[^A-Za-z0-9._-]"), "_")}.csv", csv)) }
    }

    /** SA-12: the file could not be written for the share sheet. */
    fun exportFailed(error: Throwable) {
        log.error(ErrorArea.SALES, error)
        _state.update { it.copy(export = null) }
    }

    /** The file went to the share sheet. */
    fun shared() {
        _state.update { it.copy(export = null) }
        log.step(Steps.BATCH_SALES_EXPORTED)
    }
}
