package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** EV-04: one product of the year's treatments. */
data class ProductTreatments(val product: String, val treatments: Int, val colonies: Int) {
    /** Treatments per colony treated. */
    val perColony: Double get() = if (colonies == 0) 0.0 else treatments.toDouble() / colonies
}

/** EV-04: the treatments that start in the year, per product (ignoring case and spaces around). */
object TreatmentFigures {
    fun of(year: Int, treatments: List<Treatment>): List<ProductTreatments> =
        treatments.filter { !it.meta.isDeleted && it.date.year == year }
            .sortedBy { it.date }
            .groupBy { it.product.trim().lowercase() }
            .map { (_, list) -> ProductTreatments(list.first().product.trim(), list.size, list.map { it.colonyId }.distinct().size) }
            .sortedWith(compareByDescending<ProductTreatments> { it.treatments }.thenBy { it.product.lowercase() })
}

/** EV-05: the minutes of the year per activity and apiary; [persons] are those with at least one entry. */
data class Hours(
    val totalMinutes: Int,
    val perActivity: List<Pair<ActivityType, Int>>,
    /** The apiary is null for entries without one. */
    val perApiary: List<Pair<UUID?, Int>>,
    val persons: Set<UUID>,
)

object HoursFigures {
    /** [apiaryOfColony] gives the apiary of a colony on a date (WA-14), for entries that name a colony. */
    fun of(year: Int, entries: List<TimeEntry>, apiaryOfColony: (UUID, LocalDate) -> UUID?): Hours {
        val own = entries.filter { !it.meta.isDeleted && it.date.year == year }
        return Hours(
            totalMinutes = own.sumOf { it.durationMinutes },
            perActivity = own.groupBy { it.activity }.map { (a, l) -> a to l.sumOf { it.durationMinutes } }
                .sortedWith(compareByDescending<Pair<ActivityType, Int>> { it.second }.thenBy { it.first.ordinal }),
            perApiary = own.groupBy { it.apiaryId ?: it.colonyId?.let { c -> apiaryOfColony(c, it.date) } }
                .map { (a, l) -> a to l.sumOf { it.durationMinutes } }
                .sortedByDescending { it.second },
            persons = own.map { it.personId }.toSet(),
        )
    }
}

data class MonthMoney(val month: YearMonth, val incomeCents: Long, val expenseCents: Long)

data class CategoryMoney(val category: BookingCategory, val incomeCents: Long, val expenseCents: Long)

/** EV-06: the year's money per month and per category, with the totals. */
data class YearMoney(val months: List<MonthMoney>, val categories: List<CategoryMoney>, val totals: BookingSums)

object MoneyFigures {
    /** Sales are income of the category honey sales (MO-07). */
    fun of(year: Int, bookings: List<Booking>, sales: List<SaleWithLines>): YearMoney {
        data class Item(val date: LocalDate, val category: BookingCategory, val income: Long, val expense: Long)
        val items = bookings.filter { !it.meta.isDeleted && it.date.year == year }.map {
            if (it.type == BookingType.INCOME) Item(it.date, it.category, it.amountCents.toLong(), 0) else Item(it.date, it.category, 0, it.amountCents.toLong())
        } + sales.filter { !it.sale.meta.isDeleted && it.sale.date.year == year }.map {
            Item(it.sale.date, BookingCategory.HONEY_SALES, SaleTotals.totalCents(it.lines), 0)
        }
        val months = (1..12).map { m ->
            val own = items.filter { it.date.monthValue == m }
            MonthMoney(YearMonth.of(year, m), own.sumOf { it.income }, own.sumOf { it.expense })
        }
        val categories = BookingCategory.entries.map { c ->
            val own = items.filter { it.category == c }
            CategoryMoney(c, own.sumOf { it.income }, own.sumOf { it.expense })
        }.filter { it.incomeCents != 0L || it.expenseCents != 0L }
        return YearMoney(months, categories, BookingSums(items.sumOf { it.income }, items.sumOf { it.expense }))
    }
}

/** EV-07: [centsPerKg] is null without harvest. */
data class CostPerKg(val expensesCents: Long, val grams: Long, val centsPerKg: Long?) {
    companion object {
        /** All expenses of the year divided by the kilograms of the batches dated in the year. */
        fun of(year: Int, bookings: List<Booking>, batches: List<HarvestBatch>, entries: List<HarvestEntry>, extractions: List<HarvestExtraction>): CostPerKg {
            val expenses = bookings.filter { !it.meta.isDeleted && it.type == BookingType.EXPENSE && it.date.year == year }.sumOf { it.amountCents.toLong() }
            val grams = batches.filter { !it.meta.isDeleted && it.date.year == year }.sumOf { HarvestTotals.batchTotal(it, entries, extractions).value.toLong() }
            return CostPerKg(expenses, grams, if (grams == 0L) null else Math.round(expenses * 1000.0 / grams))
        }
    }
}

data class ProductSales(val productId: UUID, val jars: Int, val grams: Long, val amountCents: Long)

data class CustomerSum(val customerId: UUID?, val amountCents: Long)

data class YearSales(val perProduct: List<ProductSales>, val perCustomer: List<CustomerSum>, val totalCents: Long)

/** EV-08: the sales of the year per product and per customer. */
object SalesFigures {
    fun of(year: Int, sales: List<SaleWithLines>): YearSales {
        val own = sales.filter { !it.sale.meta.isDeleted && it.sale.date.year == year }
        val lines = own.flatMap { entry -> entry.lines.filter { !it.meta.isDeleted }.map { entry.sale to it } }
        val perProduct = lines.groupBy { it.second.productId }.map { (id, l) ->
            ProductSales(id, l.sumOf { it.second.jars ?: 0 }, l.sumOf { (it.second.grams ?: 0).toLong() }, l.sumOf { SaleTotals.lineCents(it.second).toLong() })
        }.sortedByDescending { it.amountCents }
        val perCustomer = lines.groupBy { it.first.customerId }.map { (id, l) -> CustomerSum(id, l.sumOf { SaleTotals.lineCents(it.second).toLong() }) }
            .sortedByDescending { it.amountCents }
        return YearSales(perProduct, perCustomer, perProduct.sumOf { it.amountCents })
    }
}
