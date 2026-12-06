package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockLevels
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.repository.StockHistoryLine
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory stock with the rules of the repository the screens rely on; [fillings] are set by the test. Today is [TODAY]. */
class FakeStockRepository : StockRepository {
    val items = MutableStateFlow<List<StockItem>>(emptyList())
    val bookings = MutableStateFlow<List<StockBooking>>(emptyList())
    val fillings = MutableStateFlow<List<HarvestFilling>>(emptyList())
    val batchCodes = MutableStateFlow<Map<UUID, String>>(emptyMap())
    val deletedItems = mutableListOf<UUID>()

    /** The ids of the bookings an expense made (ST-12). */
    val fromExpense = mutableSetOf<UUID>()

    override fun observeSummaries(): Flow<List<StockSummary>> = combine(items, bookings, fillings) { items, bookings, fillings ->
        items.sortedBy { it.name.lowercase() }.map { StockSummary(it, StockLevels.levelOf(it, bookings, fillings)) }
    }

    override fun observeItem(id: UUID): Flow<StockSummary?> = observeSummaries().map { list -> list.firstOrNull { it.item.meta.id == id } }

    override fun observeHistory(id: UUID): Flow<List<StockHistoryLine>> = combine(items, bookings, fillings, batchCodes) { items, bookings, fillings, codes ->
        val item = items.find { it.meta.id == id } ?: return@combine emptyList()
        StockLevels.history(item, bookings, fillings).map { entry -> StockHistoryLine(entry, (entry as? StockEntry.Filling)?.let { codes[it.filling.batchId] }, fromExpense = (entry as? StockEntry.Manual)?.booking?.meta?.id in fromExpense) }
    }

    override fun observeBooking(id: UUID): Flow<StockBooking?> = bookings.map { list -> list.find { it.meta.id == id } }

    override fun observeLastFillingItems(): Flow<FillingStockItems?> = fillings.map { list ->
        list.firstOrNull { it.jarItemId != null || it.lidItemId != null || it.labelItemId != null }
            ?.let { FillingStockItems(it.jarItemId, it.lidItemId, it.labelItemId) }
    }

    override suspend fun createItem(input: StockItemInput): WriteResult<StockItem> = when (val result = input.toEntity(testMeta(), active = true)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid ->
            if (nameTaken(input.name, null)) {
                WriteResult.Rejected(setOf(ValidationError.STOCK_NAME_TAKEN))
            } else {
                items.value = items.value + result.value
                WriteResult.Saved(result.value)
            }
    }

    override suspend fun updateItem(id: UUID, input: StockItemInput): WriteResult<StockItem> {
        val existing = items.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.active)
        val errors = linkedSetOf<ValidationError>()
        if (result is Validated.Invalid) errors += result.errors
        if (nameTaken(input.name, id)) errors += ValidationError.STOCK_NAME_TAKEN
        val kindChanged = input.kind != existing.kind || input.unit != existing.unit
        val used = bookings.value.any { it.itemId == id } || fillings.value.any { id in listOf(it.jarItemId, it.lidItemId, it.labelItemId) }
        if (kindChanged && used) errors += ValidationError.STOCK_KIND_LOCKED
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        val saved = (result as Validated.Valid).value
        items.value = items.value.map { if (it.meta.id == id) saved else it }
        return WriteResult.Saved(saved)
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<StockItem> {
        val existing = items.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val saved = existing.copy(active = active)
        items.value = items.value.map { if (it.meta.id == id) saved else it }
        return WriteResult.Saved(saved)
    }

    override suspend fun deleteItem(id: UUID): WriteResult<Unit> {
        if (items.value.none { it.meta.id == id }) return WriteResult.NotFound
        items.value = items.value.filterNot { it.meta.id == id }
        bookings.value = bookings.value.filterNot { it.itemId == id }
        deletedItems += id
        return WriteResult.Saved(Unit)
    }

    override suspend fun book(input: StockBookingInput): WriteResult<StockBooking> {
        val item = items.value.find { it.meta.id == input.itemId } ?: return WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND))
        return when (val result = input.toEntity(testMeta(), item.unit, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                bookings.value = bookings.value + result.value
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun updateBooking(id: UUID, input: StockBookingInput): WriteResult<StockBooking> {
        val existing = bookings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        // ST-12: a booking an expense made changes with the expense.
        if (id in fromExpense) return WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE))
        val unit = items.value.find { it.meta.id == existing.itemId }?.unit ?: return WriteResult.NotFound
        return when (val result = input.copy(itemId = existing.itemId).toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), unit, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                bookings.value = bookings.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun deleteBooking(id: UUID): WriteResult<Unit> {
        if (bookings.value.none { it.meta.id == id }) return WriteResult.NotFound
        if (id in fromExpense) return WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE))
        bookings.value = bookings.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun nameTaken(name: String, except: UUID?) = items.value.any { it.meta.id != except && it.name.lowercase() == name.trim().lowercase() }
}
