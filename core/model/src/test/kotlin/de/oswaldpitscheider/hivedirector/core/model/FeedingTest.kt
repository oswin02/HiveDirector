package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// FD-01, FD-02, FD-10, FD-11: the feeds, their units and the totals.
class FeedingTest {

    private val colony = UUID(0, 1)

    private fun feeding(date: String, feed: FeedKind, amountMilli: Int?, unit: FeedUnit = feed.unit ?: FeedUnit.KILOGRAM) =
        Feeding(testMeta(), colony, null, LocalDate.parse(date), feed, unit, null, amountMilli)

    @Test
    fun `FD-01 the feeds in the order of the list`() {
        assertEquals(
            listOf(
                FeedKind.SYRUP_1_1, FeedKind.SYRUP_3_2, FeedKind.INVERT_SYRUP, FeedKind.FONDANT,
                FeedKind.HONEY, FeedKind.POLLEN_SUBSTITUTE, FeedKind.OTHER,
            ),
            FeedKind.entries,
        )
    }

    @Test
    fun `FD-02 the unit follows from the feed, only other is chosen`() {
        assertEquals(FeedUnit.LITRE, FeedKind.SYRUP_1_1.unit)
        assertEquals(FeedUnit.LITRE, FeedKind.SYRUP_3_2.unit)
        assertEquals(FeedUnit.LITRE, FeedKind.INVERT_SYRUP.unit)
        assertEquals(FeedUnit.KILOGRAM, FeedKind.FONDANT.unit)
        assertEquals(FeedUnit.KILOGRAM, FeedKind.HONEY.unit)
        assertEquals(FeedUnit.KILOGRAM, FeedKind.POLLEN_SUBSTITUTE.unit)
        assertNull(FeedKind.OTHER.unit)
        assertEquals(FeedUnit.KILOGRAM, FeedKind.OTHER.unitOr(null))
        assertEquals(FeedUnit.LITRE, FeedKind.OTHER.unitOr(FeedUnit.LITRE))
        assertEquals(FeedUnit.KILOGRAM, FeedKind.FONDANT.unitOr(FeedUnit.LITRE))
    }

    @Test
    fun `FD-10 the sum of the year has one amount per unit, litres first, and leaves out feedings without an amount`() {
        val records = listOf(
            feeding("2026-09-01", FeedKind.SYRUP_3_2, 5_000),
            feeding("2026-09-08", FeedKind.INVERT_SYRUP, 2_500),
            feeding("2026-10-01", FeedKind.FONDANT, 2_500),
            feeding("2026-10-05", FeedKind.HONEY, null),
            feeding("2025-12-31", FeedKind.SYRUP_1_1, 9_000),
        )

        assertEquals(
            listOf(FeedUnit.LITRE to 7_500, FeedUnit.KILOGRAM to 2_500),
            Feeding.yearTotal(records, 2026),
        )
        assertEquals(emptyList<Pair<FeedUnit, Int>>(), Feeding.yearTotal(records, 2024))
    }

    @Test
    fun `FD-11 the years newest first, each with the sum per feed and unit in the order of the list`() {
        val records = listOf(
            feeding("2026-10-01", FeedKind.FONDANT, 2_500),
            feeding("2026-09-01", FeedKind.SYRUP_3_2, 5_000),
            feeding("2026-09-15", FeedKind.SYRUP_3_2, 10_000),
            feeding("2026-09-20", FeedKind.OTHER, 1_000, FeedUnit.LITRE),
            feeding("2026-09-21", FeedKind.OTHER, 1_000, FeedUnit.KILOGRAM),
            feeding("2025-04-01", FeedKind.SYRUP_1_1, 3_000),
            feeding("2025-04-02", FeedKind.HONEY, null),
        )

        val years = Feeding.yearsOf(records)

        assertEquals(listOf(2026, 2025), years.map { it.year })
        assertEquals(
            listOf(
                Feeding.Total(FeedKind.SYRUP_3_2, FeedUnit.LITRE, 15_000),
                Feeding.Total(FeedKind.FONDANT, FeedUnit.KILOGRAM, 2_500),
                Feeding.Total(FeedKind.OTHER, FeedUnit.LITRE, 1_000),
                Feeding.Total(FeedKind.OTHER, FeedUnit.KILOGRAM, 1_000),
            ),
            years[0].totals,
        )
        assertEquals(listOf(Feeding.Total(FeedKind.SYRUP_1_1, FeedUnit.LITRE, 3_000)), years[1].totals)
        assertEquals(listOf("2026-10-01", "2026-09-21", "2026-09-20", "2026-09-15", "2026-09-01"), years[0].records.map { it.date.toString() })
    }
}
