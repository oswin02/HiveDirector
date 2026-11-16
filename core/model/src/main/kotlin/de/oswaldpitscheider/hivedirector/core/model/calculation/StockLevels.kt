package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import java.util.UUID

/** ST-11: one line of an item's history. */
sealed interface StockEntry {
    /** A booking by hand or one made by an expense (ST-05, ST-07). */
    data class Manual(val booking: StockBooking) : StockEntry

    /** A filling that took [quantityMilli] (negative) out of the item (ST-06). */
    data class Filling(val filling: HarvestFilling, val quantityMilli: Int) : StockEntry
}

/**
 * ST-04, ADR 0077: the stock of an item is calculated, never stored: its bookings minus 1000 times the jars of every
 * filling that names it as jar, lid or label item. Deleted records are not counted.
 */
object StockLevels {
    fun levelOf(item: StockItem, bookings: List<StockBooking>, fillings: List<HarvestFilling>): Int =
        bookings.filter { it.itemId == item.meta.id && !it.meta.isDeleted }.sumOf { it.quantityMilli } +
            fillings.filter { !it.meta.isDeleted }.sumOf { takenBy(it, item.meta.id) }

    /** ST-08: the stock is below zero when a booking is missing. */
    fun isNegative(levelMilli: Int): Boolean = levelMilli < 0

    /** ST-09: an active item with a minimum is low at or below it. */
    fun isLow(item: StockItem, levelMilli: Int): Boolean = item.active && item.minimumMilli != null && levelMilli <= item.minimumMilli

    /** ST-11: bookings and fillings of the item, newest first. */
    fun history(item: StockItem, bookings: List<StockBooking>, fillings: List<HarvestFilling>): List<StockEntry> {
        val manual = bookings.filter { it.itemId == item.meta.id && !it.meta.isDeleted }.map { StockEntry.Manual(it) }
        val filled = fillings.filter { !it.meta.isDeleted && takenBy(it, item.meta.id) != 0 }.map { StockEntry.Filling(it, takenBy(it, item.meta.id)) }
        return (manual + filled).sortedWith(
            compareByDescending<StockEntry> { it.date() }.thenByDescending { it.updatedAt() },
        )
    }

    /** Thousandths a filling takes out of [itemId]: one piece per jar for each slot that names it (ST-06). */
    private fun takenBy(filling: HarvestFilling, itemId: UUID): Int =
        -1000 * filling.jars * listOf(filling.jarItemId, filling.lidItemId, filling.labelItemId).count { it == itemId }

    private fun StockEntry.date() = when (this) {
        is StockEntry.Manual -> booking.date
        is StockEntry.Filling -> filling.date
    }

    private fun StockEntry.updatedAt() = when (this) {
        is StockEntry.Manual -> booking.meta.updatedAt
        is StockEntry.Filling -> filling.meta.updatedAt
    }
}
