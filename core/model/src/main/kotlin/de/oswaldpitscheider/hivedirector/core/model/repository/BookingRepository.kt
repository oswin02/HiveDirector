package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import java.util.UUID

/** MO-08: the stock item an expense of material, feed or treatment bought, and how much; [quantityMilli] is positive. */
data class ExpenseStock(val itemId: UUID, val quantityMilli: Int)

/** Income and expenses of the operation (MO-01 to MO-08, ADR 0075). Reads return live records only. */
interface BookingRepository {
    /** The bookings dated in [month], the newest first (MO-06). */
    fun observeMonth(month: YearMonth): Flow<List<Booking>>

    /** All bookings; for the rate suggested per category (MO-04) and the export. */
    fun observeAll(): Flow<List<Booking>>

    fun observe(id: UUID): Flow<Booking?>

    /** MO-08: the stock item and quantity the expense booked in, or null when it booked nothing. */
    fun observeStock(bookingId: UUID): Flow<ExpenseStock?>

    /** All own subcategories, by category and name, ignoring case (MO-03). */
    fun observeSubcategories(): Flow<List<BookingSubcategory>>

    /**
     * MO-01: saves a booking. With [expenseStock] the expense books the quantity into the item's stock in the same step (MO-08,
     * ST-07); only expenses of material, feed and treatment may.
     */
    suspend fun create(input: BookingInput, expenseStock: ExpenseStock? = null): WriteResult<Booking>

    /** MO-08: changing the expense changes its stock booking; taking [expenseStock] away deletes it. */
    suspend fun update(id: UUID, input: BookingInput, expenseStock: ExpenseStock? = null): WriteResult<Booking>

    /** MO-08: deleting the expense deletes its stock booking. */
    suspend fun delete(id: UUID): WriteResult<Unit>

    suspend fun createSubcategory(input: BookingSubcategoryInput): WriteResult<BookingSubcategory>

    suspend fun renameSubcategory(id: UUID, name: String): WriteResult<BookingSubcategory>

    /** MO-03: bookings keep their category and show no subcategory. */
    suspend fun deleteSubcategory(id: UUID): WriteResult<Unit>
}
