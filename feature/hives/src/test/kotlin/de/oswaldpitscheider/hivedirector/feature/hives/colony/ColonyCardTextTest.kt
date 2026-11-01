package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyGlance
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate

class ColonyCardTextTest {

    private val today = LocalDate.parse("2026-11-01")

    @ParameterizedTest(name = "{0} days ago")
    @CsvSource("0, TODAY, 0", "1, YESTERDAY, 1", "4, DAYS, 4", "13, DAYS, 13", "14, WEEKS, 2", "27, WEEKS, 3", "59, WEEKS, 8", "60, MONTHS, 2", "400, MONTHS, 13")
    fun `LF-04 the latest inspection is told relative to today`(daysAgo: Long, unit: InspectionAge.Unit, count: Int) {
        assertEquals(InspectionAge(unit, count), InspectionAge.of(today.minusDays(daysAgo), today))
    }

    @Test
    fun `LF-04 without an inspection the age says so`() {
        assertEquals(InspectionAge(InspectionAge.Unit.NONE, 0), InspectionAge.of(null, today))
    }

    private fun glance(withdrawalUntil: String? = null, next: String? = null) =
        ColonyGlance(null, null, withdrawalUntil?.let(LocalDate::parse), next?.let(LocalDate::parse))

    @Test
    fun `LF-05 an active withdrawal period is noted with its end`() {
        assertEquals(
            listOf(ColonyNote.Withdrawal(LocalDate.parse("2026-11-12"))),
            ColonyNote.of(glance(withdrawalUntil = "2026-11-12"), ColonyStatus.ACTIVE, today),
        )
    }

    @Test
    fun `LF-05 an overdue inspection is noted, after the withdrawal period`() {
        assertEquals(
            listOf(ColonyNote.Withdrawal(LocalDate.parse("2026-11-12")), ColonyNote.InspectionOverdue),
            ColonyNote.of(glance(withdrawalUntil = "2026-11-12", next = "2026-10-31"), ColonyStatus.ACTIVE, today),
        )
    }

    @ParameterizedTest(name = "due in {0} days")
    @CsvSource("0", "1", "6")
    fun `LF-05 an inspection due within the next 6 days is noted with the days left`(days: Long) {
        assertEquals(
            listOf(ColonyNote.InspectionSoon(days.toInt())),
            ColonyNote.of(glance(next = today.plusDays(days).toString()), ColonyStatus.ACTIVE, today),
        )
    }

    @Test
    fun `LF-05 an inspection due in 7 days or later is not noted`() {
        assertEquals(emptyList<ColonyNote>(), ColonyNote.of(glance(next = "2026-11-08"), ColonyStatus.ACTIVE, today))
    }

    @Test
    fun `LF-05 colonies that are not active get no inspection note`() {
        assertEquals(emptyList<ColonyNote>(), ColonyNote.of(glance(next = "2026-10-01"), ColonyStatus.DEAD, today))
    }
}
