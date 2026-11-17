package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.time.LocalDate
import java.time.YearMonth

/** MO-09: the period of an export: a month, a quarter, a year or two dates, both days included. */
data class ExportPeriod(val from: LocalDate, val to: LocalDate) {
    init {
        require(!to.isBefore(from)) { "The period ends before it starts" }
    }

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(from) && !date.isAfter(to)

    /** `hivedirector-bookings-<from>-<to>.zip` (MO-09). */
    val fileName: String get() = "hivedirector-bookings-$from-$to.zip"

    companion object {
        fun month(month: YearMonth) = ExportPeriod(month.atDay(1), month.atEndOfMonth())

        /** The calendar quarter that holds [month]. */
        fun quarter(month: YearMonth): ExportPeriod {
            val first = YearMonth.of(month.year, (month.monthValue - 1) / 3 * 3 + 1)
            return ExportPeriod(first.atDay(1), first.plusMonths(2).atEndOfMonth())
        }

        fun year(year: Int) = ExportPeriod(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
    }
}
