package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType

/** MO-06: the income and the expenses of some bookings; the result is their difference. */
data class BookingSums(val incomeCents: Long, val expenseCents: Long) {
    val resultCents: Long get() = incomeCents - expenseCents

    constructor(incomeCents: Int, expenseCents: Int) : this(incomeCents.toLong(), expenseCents.toLong())
}

/** MO-06: the sums and the filters of the booking list. */
object BookingTotals {
    fun of(bookings: List<Booking>): BookingSums = BookingSums(
        incomeCents = bookings.filter { !it.meta.isDeleted && it.type == BookingType.INCOME }.sumOf { it.amountCents.toLong() },
        expenseCents = bookings.filter { !it.meta.isDeleted && it.type == BookingType.EXPENSE }.sumOf { it.amountCents.toLong() },
    )

    /** The bookings of [type] (both when null) and [category] (all when null), by date, the newest first. */
    fun list(bookings: List<Booking>, type: BookingType?, category: BookingCategory?): List<Booking> =
        bookings.filter { !it.meta.isDeleted && (type == null || it.type == type) && (category == null || it.category == category) }
            .sortedWith(compareByDescending<Booking> { it.date }.thenByDescending { it.meta.updatedAt })
}
