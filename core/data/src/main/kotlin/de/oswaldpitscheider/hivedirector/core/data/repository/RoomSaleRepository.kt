package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

class RoomSaleRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : SaleRepository {
    private val sales = db.salesDao()

    override fun observeMonth(month: YearMonth): Flow<List<SaleWithLines>> =
        combine(sales.observeSalesBetween(month.atDay(1), month.atEndOfMonth()), sales.observeVisibleLinesBetween(month.atDay(1), month.atEndOfMonth())) { rows, lines -> join(rows.map { it.toDomain() }, lines.map { it.toDomain() }) }

    override fun observeAll(): Flow<List<SaleWithLines>> =
        combine(sales.observeLiveSales(), sales.observeVisibleLines()) { rows, lines -> join(rows.map { it.toDomain() }, lines.map { it.toDomain() }) }

    override fun observe(id: UUID): Flow<SaleWithLines?> =
        combine(sales.observeLiveSale(id), sales.observeVisibleLinesOfSale(id)) { row, lines ->
            row?.let { join(listOf(it.toDomain()), lines.map { l -> l.toDomain() }).single() }
        }

    override suspend fun create(sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines> {
        val stamp = stamp(clock, devices)
        return db.withTransaction { save(null, sale, lines, stamp) }
    }

    override suspend fun update(id: UUID, sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            this.sales.findLiveSale(id) ?: return@withTransaction WriteResult.NotFound
            save(id, sale, lines, stamp)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveSale(id) ?: return@withTransaction WriteResult.NotFound
            val sale = row.toDomain()
            sales.updateSale(sale.copy(meta = stamp.delete(sale.meta)).toEntity(row.meta.syncedVersion))
            // SA-13: the lines share the sale's deletedAt, so they can be restored together (ADR 0010).
            sales.deleteLiveLinesOfSale(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    /** Saves a new sale, or the sale [id] with its lines replaced; nothing is written when something is wrong. */
    private suspend fun save(id: UUID?, input: SaleInput, lineInputs: List<SaleLineInput>, stamp: RecordStamp): WriteResult<SaleWithLines> {
        val existing = id?.let { sales.findLiveSale(it) }
        val meta: RecordMeta = existing?.let { stamp.touch(it.meta.toDomain()) } ?: stamp.newMeta(ids)
        val errors = linkedSetOf<ValidationError>()
        val saleResult = input.toEntity(meta, stamp.today(zones.zone()))
        if (saleResult is Validated.Invalid) errors += saleResult.errors
        if (lineInputs.isEmpty()) errors += ValidationError.SALE_EMPTY
        val customerId = input.customerId
        if (customerId != null && sales.findLiveCustomer(customerId) == null) errors += ValidationError.CUSTOMER_NOT_FOUND
        val lines = lineInputs.map { line ->
            val product = line.productId?.let { sales.findLiveProduct(it)?.toDomain() }
            if (line.productId != null && product == null) errors += ValidationError.PRODUCT_NOT_FOUND
            val batchId = line.batchId
            if (batchId != null && db.harvestBatchDao().findLive(batchId) == null) errors += ValidationError.BATCH_NOT_FOUND
            val result = line.toEntity(stamp.newMeta(ids), meta.id, product)
            // A missing product has its own message above.
            if (result is Validated.Invalid) errors += if (line.productId != null) result.errors - ValidationError.SALE_LINE_PRODUCT_MISSING else result.errors
            (result as? Validated.Valid)?.value
        }
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        val sale = (saleResult as Validated.Valid).value
        if (existing == null) sales.insertSale(sale.toEntity(syncedVersion = null)) else sales.updateSale(sale.toEntity(existing.meta.syncedVersion))
        if (existing != null) sales.deleteLiveLinesOfSale(sale.meta.id, stamp.at, stamp.by)
        val saved = lines.filterNotNull()
        saved.forEach { sales.insertLine(it.toEntity(syncedVersion = null)) }
        return WriteResult.Saved(SaleWithLines(sale, saved))
    }

    private fun join(sales: List<Sale>, lines: List<SaleLine>): List<SaleWithLines> {
        val byId = lines.groupBy { it.saleId }
        return sales.map { SaleWithLines(it, byId[it.meta.id].orEmpty()) }
    }
}
