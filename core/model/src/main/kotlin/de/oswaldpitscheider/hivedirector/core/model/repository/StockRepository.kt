package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockLevels
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** ST-04, ST-09: an item with its calculated stock in thousandths of its unit. */
data class StockSummary(val item: StockItem, val levelMilli: Int) {
    val low: Boolean get() = StockLevels.isLow(item, levelMilli)
    val negative: Boolean get() = StockLevels.isNegative(levelMilli)
}

/**
 * ST-11: a line of an item's history; [batchCode] names the batch of a filling, null when it is gone. [fromExpense] marks a
 * booking an expense made: it is changed and deleted with the expense, not on its own (ST-12).
 */
data class StockHistoryLine(val entry: StockEntry, val batchCode: String?, val fromExpense: Boolean = false)

/** ST-06: the jar, lid and label item of a filling. */
data class FillingStockItems(val jarItemId: UUID?, val lidItemId: UUID?, val labelItemId: UUID?)

/** The stock of the operation (ST-01 to ST-12, ADR 0077). Reads return live records only. */
interface StockRepository {
    /** All items by name, ignoring case, the inactive ones included, each with its stock (ST-09). */
    fun observeSummaries(): Flow<List<StockSummary>>

    fun observeItem(id: UUID): Flow<StockSummary?>

    /** ST-11: the bookings and fillings of an item, newest first. */
    fun observeHistory(id: UUID): Flow<List<StockHistoryLine>>

    fun observeBooking(id: UUID): Flow<StockBooking?>

    /** ST-06: the items of the newest filling that names any, or null; offered for the next filling. */
    fun observeLastFillingItems(): Flow<FillingStockItems?>

    suspend fun createItem(input: StockItemInput): WriteResult<StockItem>

    /** ST-02: kind and unit stay as they are once the item has a booking or a filling. */
    suspend fun updateItem(id: UUID, input: StockItemInput): WriteResult<StockItem>

    /** An inactive item is offered no more but keeps its history (ST-01). */
    suspend fun setActive(id: UUID, active: Boolean): WriteResult<StockItem>

    /** ST-12: deletes the item with its bookings; fillings keep the reference. */
    suspend fun deleteItem(id: UUID): WriteResult<Unit>

    suspend fun book(input: StockBookingInput): WriteResult<StockBooking>

    suspend fun updateBooking(id: UUID, input: StockBookingInput): WriteResult<StockBooking>

    suspend fun deleteBooking(id: UUID): WriteResult<Unit>
}
