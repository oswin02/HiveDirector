package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.calculation.SaleTotals
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import java.util.UUID

/** The products honey is sold as (SA-01). Reads return live records only. */
interface ProductRepository {
    /** All products by name, ignoring case, the inactive ones included; a sale offers only the active ones. */
    fun observeAll(): Flow<List<Product>>

    fun observe(id: UUID): Flow<Product?>

    suspend fun create(input: ProductInput): WriteResult<Product>

    suspend fun update(id: UUID, input: ProductInput): WriteResult<Product>

    /** An inactive product is offered no more but stays on the sales. */
    suspend fun setActive(id: UUID, active: Boolean): WriteResult<Product>

    /** SA-13: sales keep the reference and show "deleted product". */
    suspend fun delete(id: UUID): WriteResult<Unit>
}

/** The customers of the operation (SA-02). Reads return live records only. */
interface CustomerRepository {
    /** All customers by name, ignoring case, the inactive ones included. */
    fun observeAll(): Flow<List<Customer>>

    fun observe(id: UUID): Flow<Customer?>

    suspend fun create(input: CustomerInput): WriteResult<Customer>

    suspend fun update(id: UUID, input: CustomerInput): WriteResult<Customer>

    suspend fun setActive(id: UUID, active: Boolean): WriteResult<Customer>

    /** SA-13: sales keep the reference and show "deleted customer". */
    suspend fun delete(id: UUID): WriteResult<Unit>
}

/** SA-03: a sale with its live lines; the total is calculated. */
data class SaleWithLines(val sale: Sale, val lines: List<SaleLine>) {
    val totalCents: Long get() = SaleTotals.totalCents(lines)
}

/** The sales of honey (SA-03 to SA-07, SA-13). Reads return live records only. */
interface SaleRepository {
    /** The sales dated in [month], the newest first (SA-07). */
    fun observeMonth(month: YearMonth): Flow<List<SaleWithLines>>

    /** All sales, e.g. for the stock of the batches and the export. */
    fun observeAll(): Flow<List<SaleWithLines>>

    fun observe(id: UUID): Flow<SaleWithLines?>

    /** SA-03: saves a sale with at least one line, in one step. */
    suspend fun create(sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines>

    /** SA-03: the lines of the sale are replaced by [lines]. */
    suspend fun update(id: UUID, sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines>

    /** SA-13: deletes the sale with its lines. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
