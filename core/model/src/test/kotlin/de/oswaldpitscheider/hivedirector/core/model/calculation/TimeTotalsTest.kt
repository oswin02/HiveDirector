package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// TT-05: the totals of a month or a year.
class TimeTotalsTest {

    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val anna = UUID.fromString("00000000-0000-4000-8000-000000000012")
    private val linde = UUID.fromString("00000000-0000-4000-8000-0000000000a1")
    private val date = LocalDate.of(2026, 8, 1)

    private fun entry(person: UUID, minutes: Int, activity: ActivityType, apiary: UUID? = null, colony: UUID? = null) =
        TimeEntry(testMeta(), person, date, minutes, activity, apiary, colony)

    @Test
    fun `TT-05 the totals are per activity, per apiary and per person, and the sum`() {
        val totals = TimeTotals.of(
            listOf(
                entry(hans, 90, ActivityType.INSPECTION, apiary = linde),
                entry(hans, 30, ActivityType.INSPECTION),
                entry(anna, 120, ActivityType.HARVEST, apiary = linde),
                entry(anna, 45, ActivityType.FEEDING, colony = UUID.randomUUID()),
            ),
        )

        assertEquals(285, totals.minutes)
        assertEquals(mapOf(ActivityType.INSPECTION to 120, ActivityType.HARVEST to 120, ActivityType.FEEDING to 45), totals.byActivity)
        assertEquals(mapOf(linde to 210, null to 75), totals.byApiary)
        assertEquals(mapOf(hans to 120, anna to 165), totals.byPerson)
    }

    @Test
    fun `TT-05 without entries everything is zero`() {
        assertEquals(TimeTotals(0, emptyMap(), emptyMap(), emptyMap()), TimeTotals.of(emptyList()))
    }

    @Test
    fun `TT-05 the biggest part comes first`() {
        val totals = TimeTotals.of(listOf(entry(hans, 10, ActivityType.OTHER), entry(hans, 50, ActivityType.WORKSHOP), entry(hans, 30, ActivityType.FEEDING)))

        assertEquals(listOf(ActivityType.WORKSHOP, ActivityType.FEEDING, ActivityType.OTHER), totals.byActivity.keys.toList())
    }
}
