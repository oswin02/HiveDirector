package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

// EV-04 to EV-08: the key figures of a year.
class YearFiguresTest {

    private val c1 = UUID(3, 1)
    private val c2 = UUID(3, 2)
    private val apiaryA = UUID(2, 1)
    private val apiaryB = UUID(2, 2)
    private val anna = UUID(4, 1)
    private val ben = UUID(4, 2)

    private fun treatment(colony: UUID, date: String, product: String) = Treatment(testMeta(), colony, LocalDate.parse(date), null, product, null, 0)

    @Test
    fun `EV-04 treatments starting in the year are counted per product with the colonies treated`() {
        val figures = TreatmentFigures.of(
            2026,
            listOf(
                treatment(c1, "2026-08-10", "Oxalsäure"), treatment(c2, "2026-08-10", " oxalsäure "), treatment(c1, "2026-12-10", "Oxalsäure"),
                treatment(c1, "2026-09-01", "Ameisensäure"), treatment(c1, "2025-12-31", "Oxalsäure"),
            ),
        )

        assertEquals(listOf("Oxalsäure", "Ameisensäure"), figures.map { it.product })
        assertEquals(listOf(3, 1), figures.map { it.treatments })
        assertEquals(listOf(2, 1), figures.map { it.colonies })
        assertEquals(1.5, figures[0].perColony, 0.001)
    }

    private fun time(person: UUID, date: String, minutes: Int, activity: ActivityType, apiary: UUID? = null, colony: UUID? = null) =
        TimeEntry(testMeta(), person, LocalDate.parse(date), minutes, activity, apiary, colony)

    @Test
    fun `EV-05 the hours of the year are summed per activity and per apiary, a colony counts for its apiary on the date`() {
        val entries = listOf(
            time(anna, "2026-05-01", 60, ActivityType.INSPECTION, apiary = apiaryA),
            time(anna, "2026-05-02", 30, ActivityType.INSPECTION, colony = c1),
            time(ben, "2026-05-03", 90, ActivityType.WORKSHOP),
            time(ben, "2025-05-03", 500, ActivityType.WORKSHOP),
        )

        val hours = HoursFigures.of(2026, entries) { colony, _ -> if (colony == c1) apiaryB else null }

        assertEquals(180, hours.totalMinutes)
        assertEquals(listOf(ActivityType.INSPECTION to 90, ActivityType.WORKSHOP to 90), hours.perActivity)
        assertEquals(setOf(apiaryA to 60, apiaryB to 30, null to 90), hours.perApiary.toSet())
        assertEquals(setOf(anna, ben), hours.persons)
    }

    private fun booking(type: BookingType, category: BookingCategory, date: String, cents: Int) =
        Booking(testMeta(), type, LocalDate.parse(date), category, null, cents)

    private fun saleOf(date: String, customer: UUID?, product: UUID, jars: Int?, grams: Int?, price: Int): SaleWithLines {
        val sale = Sale(testMeta(), LocalDate.parse(date), customer)
        return SaleWithLines(sale, listOf(SaleLine(testMeta(), sale.meta.id, product, UUID(5, 1), if (jars != null) 500 else null, jars, grams, price)))
    }

    private val p1 = UUID(6, 1)
    private val p2 = UUID(6, 2)

    @Test
    fun `EV-06 bookings and sales of the year per month and category with totals`() {
        val bookings = listOf(
            booking(BookingType.EXPENSE, BookingCategory.MATERIAL, "2026-03-05", 5_000),
            booking(BookingType.INCOME, BookingCategory.SUBSIDIES, "2026-03-20", 20_000),
            booking(BookingType.EXPENSE, BookingCategory.MATERIAL, "2025-03-05", 99_999),
        )
        val sales = listOf(saleOf("2026-07-02", null, p1, 10, null, 800), saleOf("2025-07-02", null, p1, 10, null, 800))

        val money = MoneyFigures.of(2026, bookings, sales)

        assertEquals(12, money.months.size)
        assertEquals(listOf(20_000L to 5_000L), money.months.filter { it.month == YearMonth.of(2026, 3) }.map { it.incomeCents to it.expenseCents })
        assertEquals(listOf(8_000L to 0L), money.months.filter { it.month == YearMonth.of(2026, 7) }.map { it.incomeCents to it.expenseCents })
        assertEquals(
            setOf(Triple(BookingCategory.MATERIAL, 0L, 5_000L), Triple(BookingCategory.SUBSIDIES, 20_000L, 0L), Triple(BookingCategory.HONEY_SALES, 8_000L, 0L)),
            money.categories.map { Triple(it.category, it.incomeCents, it.expenseCents) }.toSet(),
        )
        assertEquals(28_000L to 5_000L, money.totals.incomeCents to money.totals.expenseCents)
        assertEquals(23_000L, money.totals.resultCents)
    }

    private fun batch(date: String) = HarvestBatch(testMeta(), "B$date", LocalDate.parse(date))

    @Test
    fun `EV-07 all expenses of the year divided by the kilograms of the batches of the year`() {
        val b = batch("2026-06-10")
        val old = batch("2025-06-10")
        val entries = listOf(HarvestEntry(testMeta(), b.meta.id, null, Grams(30_000)), HarvestEntry(testMeta(), old.meta.id, null, Grams(99_000)))
        val extractions = listOf(HarvestExtraction(testMeta(), b.meta.id, LocalDate.parse("2026-06-12"), null, Grams(10_000)))
        val bookings = listOf(
            booking(BookingType.EXPENSE, BookingCategory.MATERIAL, "2026-03-05", 50_000),
            booking(BookingType.EXPENSE, BookingCategory.FEED, "2026-04-05", 30_000),
            booking(BookingType.INCOME, BookingCategory.SUBSIDIES, "2026-04-05", 70_000),
            booking(BookingType.EXPENSE, BookingCategory.FEED, "2025-04-05", 70_000),
        )

        val cost = CostPerKg.of(2026, bookings, listOf(b, old), entries, extractions)

        assertEquals(listOf(80_000L, 40_000L, 2_000L), listOf(cost.expensesCents, cost.grams, cost.centsPerKg))
    }

    @Test
    fun `EV-07 without harvest there is no cost per kilogram`() {
        assertNull(CostPerKg.of(2026, listOf(booking(BookingType.EXPENSE, BookingCategory.FEED, "2026-04-05", 100)), emptyList(), emptyList(), emptyList()).centsPerKg)
    }

    @Test
    fun `EV-08 sales of the year per product and per customer, sales without a customer together`() {
        val shop = UUID(7, 1)
        val sales = listOf(
            saleOf("2026-07-02", shop, p1, 10, null, 800),
            saleOf("2026-08-02", shop, p1, 5, null, 800),
            saleOf("2026-08-03", null, p2, null, 2_500, 1_600),
            saleOf("2025-08-03", shop, p2, null, 9_000, 1_600),
        )

        val figures = SalesFigures.of(2026, sales)

        assertEquals(listOf(Triple(p1, 15, 12_000L), Triple(p2, 0, 4_000L)), figures.perProduct.map { Triple(it.productId, it.jars, it.amountCents) })
        assertEquals(2_500L, figures.perProduct.last().grams)
        assertEquals(listOf(shop to 12_000L, null to 4_000L), figures.perCustomer.map { it.customerId to it.amountCents })
        assertEquals(16_000L, figures.totalCents)
    }
}
