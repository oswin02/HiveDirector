package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** SY-22: older dated records leave the main file for the file of their year. */
class YearSplitTest {
    private val today = LocalDate.of(2026, 11, 24)

    private fun inspectionOn(n: Int, date: String): SyncItem.Live =
        SyncItem.Live(SyncFixtures.inspection.copy(meta = SyncFixtures.meta(n), date = LocalDate.parse(date)))

    private fun live(vararg records: SyncedRecord) = records.map { SyncItem.Live(it) }

    @Test
    fun `SY-22 dated records of the current and the previous year stay in the main file, older ones go to their year`() {
        val current = inspectionOn(101, "2026-03-01")
        val previous = inspectionOn(102, "2025-01-01")
        val older = inspectionOn(103, "2024-12-31")
        val oldest = inspectionOn(104, "2019-06-01")

        val split = YearSplit.split(listOf(current, previous, older, oldest), today)

        assertEquals(setOf(current, previous), split.main.toSet())
        assertEquals(mapOf(2024 to listOf(older), 2019 to listOf(oldest)).toSortedMap(), split.years.toSortedMap())
    }

    @Test
    fun `SY-22 all six dated kinds are split, other records stay in the main file`() {
        val old = LocalDate.of(2020, 5, 5)
        val dated = live(
            SyncFixtures.inspection.copy(date = old),
            SyncFixtures.treatment.copy(date = old),
            SyncFixtures.needleTest.copy(date = old),
            SyncFixtures.sugarTest.copy(date = old),
            SyncFixtures.combChange.copy(date = old),
            SyncFixtures.feeding.copy(date = old),
        )
        val others = live(SyncFixtures.apiary, SyncFixtures.colony, SyncFixtures.placement, SyncFixtures.batch)

        val split = YearSplit.split(dated + others, today)

        assertEquals(dated.toSet(), split.years.getValue(2020).toSet())
        assertEquals(others.toSet(), split.main.toSet())
    }

    @Test
    fun `RS-21 SY-22 series, mating nucs and stations stay in the main file whatever their age`() {
        val old = LocalDate.of(2018, 5, 20)
        val records = live(
            SyncFixtures.rearingSeries.copy(graftDate = old), SyncFixtures.rearingCell.copy(givenDate = old), SyncFixtures.matingStation.copy(seasonEnd = old),
        )

        val split = YearSplit.split(records, today)

        assertEquals(records, split.main)
        assertEquals(emptyMap<Int, List<SyncItem>>(), split.years)
    }

    @Test
    fun `CA-17 SY-22 an event stays in the main file whatever its age`() {
        val oldEvent = SyncFixtures.calendarEvent.copy(startDate = LocalDate.of(2018, 3, 12))

        val split = YearSplit.split(live(oldEvent), today)

        assertEquals(live(oldEvent), split.main)
        assertEquals(emptyMap<Int, List<SyncItem>>(), split.years)
    }

    @Test
    fun `SY-22 a tombstone stays in the main file whatever the age of its record`() {
        val tombstone = SyncItem.Tombstone(RecordKind.INSPECTION, SyncFixtures.meta(105, deletedAt = SyncFixtures.AT))

        val split = YearSplit.split(listOf(tombstone), today)

        assertEquals(listOf(tombstone), split.main)
        assertTrue(split.years.isEmpty())
    }

    @Test
    fun `SY-23 a record whose date moved into another year is placed by its new date`() {
        val moved = inspectionOn(106, "2022-02-02")
        val back = (moved.record as Inspection).copy(date = LocalDate.of(2026, 1, 1))

        assertEquals(setOf(2022), YearSplit.split(listOf(moved), today).years.keys)
        assertEquals(listOf(SyncItem.Live(back)), YearSplit.split(listOf(SyncItem.Live(back)), today).main)
    }

    @Test
    fun `SY-22 when the year turns, the records of the year before the previous one move out`() {
        val item = inspectionOn(107, "2025-12-31")

        assertEquals(listOf(item), YearSplit.split(listOf(item), LocalDate.of(2026, 12, 31)).main)
        assertEquals(listOf(item), YearSplit.split(listOf(item), LocalDate.of(2027, 1, 1)).years[2025])
    }
}
