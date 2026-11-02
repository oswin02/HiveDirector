package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class HiveStaysTest {

    private val today = LocalDate.parse("2026-11-02")
    private val home = UUID.randomUUID()
    private val crop = UUID.randomUUID()
    private val other = UUID.randomUUID()
    private val h1 = UUID.randomUUID()
    private val h2 = UUID.randomUUID()

    private fun stay(hive: UUID, apiary: UUID, from: String, to: String? = null) =
        HiveStay(testMeta(), hive, apiary, LocalDate.parse(from), to?.let(LocalDate::parse))

    @Test
    fun `WA-11 the current apiary is the one of the open stay, and on a move day the new stay applies`() {
        val stays = listOf(stay(h1, home, "2026-03-01", "2026-06-01"), stay(h1, crop, "2026-06-01"))

        assertEquals(crop, HiveStays.currentApiary(h1, stays))
        assertEquals(home, HiveStays.apiaryOn(h1, LocalDate.parse("2026-05-31"), stays))
        assertEquals(crop, HiveStays.apiaryOn(h1, LocalDate.parse("2026-06-01"), stays))
        assertNull(HiveStays.apiaryOn(h1, LocalDate.parse("2026-02-01"), stays))
        assertNull(HiveStays.currentApiary(h2, stays))
    }

    @Test
    fun `WA-12 a migration ends every chosen hive's open stay on the day and starts one at the target`() {
        val open1 = stay(h1, home, "2026-03-01")
        val open2 = stay(h2, home, "2026-04-01")

        val plan = (HiveStays.migrate(listOf(h1, h2), crop, today, today, listOf(open1, open2)) as HiveStays.Migration.Planned)

        assertEquals(listOf(open1.copy(to = today), open2.copy(to = today)), plan.closed)
        assertEquals(listOf(h1, h2), plan.started)
    }

    @Test
    fun `WA-12 a hive without a stay just starts one, a hive at the target already is left as it is`() {
        val atCrop = stay(h2, crop, "2026-04-01")

        val plan = (HiveStays.migrate(listOf(h1, h2), crop, today, today, listOf(atCrop)) as HiveStays.Migration.Planned)

        assertEquals(emptyList<HiveStay>(), plan.closed)
        assertEquals(listOf(h1), plan.started)
    }

    @Test
    fun `WA-12 a date in the future or before an open stay began moves no hive at all`() {
        val stays = listOf(stay(h1, home, "2026-03-01"), stay(h2, home, "2026-10-01"))

        assertEquals(HiveStays.Migration.Rejected(ValidationError.DATE_IN_FUTURE), HiveStays.migrate(listOf(h1), crop, today.plusDays(1), today, stays))
        assertEquals(
            HiveStays.Migration.Rejected(ValidationError.STAY_OVERLAPS),
            HiveStays.migrate(listOf(h1, h2), crop, LocalDate.parse("2026-09-01"), today, stays),
        )
    }

    @Test
    fun `WA-14 the apiary of a record is where the colony's hive stood on its date`() {
        val colony = UUID.randomUUID()
        val placements = listOf(
            ColonyPlacement(testMeta(), colony, h1, LocalDate.parse("2026-03-01"), LocalDate.parse("2026-05-01")),
            ColonyPlacement(testMeta(), colony, h2, LocalDate.parse("2026-05-01")),
        )
        val stays = listOf(stay(h1, home, "2026-01-01"), stay(h2, home, "2026-01-01", "2026-06-01"), stay(h2, crop, "2026-06-01"))

        assertEquals(home, HiveStays.apiaryOfColony(colony, LocalDate.parse("2026-04-01"), placements, stays))
        assertEquals(crop, HiveStays.apiaryOfColony(colony, LocalDate.parse("2026-07-01"), placements, stays))
        assertNull(HiveStays.apiaryOfColony(colony, LocalDate.parse("2026-02-01"), placements, stays))
    }

    @Test
    fun `WA-15 hives that all came from the same apiary on the same day are offered back to it`() {
        val stays = listOf(
            stay(h1, home, "2026-03-01", "2026-06-01"), stay(h1, crop, "2026-06-01"),
            stay(h2, home, "2026-03-01", "2026-06-01"), stay(h2, crop, "2026-06-01"),
        )

        assertEquals(home, HiveStays.backTo(listOf(h1, h2), stays))
        val otherDay = stays.map { if (it.hiveId == h2 && it.to == null) it.copy(from = LocalDate.parse("2026-06-02")) else it }
        assertNull(HiveStays.backTo(listOf(h1, h2), otherDay))
        val otherOrigin = stays.map { if (it.hiveId == h2 && it.to != null) it.copy(apiaryId = other) else it }
        assertNull(HiveStays.backTo(listOf(h1, h2), otherOrigin))
    }
}
