package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.util.UUID

class DueDateCalculatorTest {

    private val colony = Colony(testMeta(), name = "Linde")
    private val hive = UUID.fromString("00000000-0000-0000-0000-0000000000a1")
    private val summer = LocalDate.parse("2026-06-15")
    private val autumn = LocalDate.parse("2026-10-15")

    private fun inspection(date: String, colonyId: UUID = colony.meta.id) =
        Inspection(testMeta(), colonyId = colonyId, date = LocalDate.parse(date))

    private fun placement(from: String, to: String? = null) =
        ColonyPlacement(testMeta(), colony.meta.id, hive, LocalDate.parse(from), to?.let(LocalDate::parse))

    private fun due(
        colony: Colony = this.colony,
        inspections: List<Inspection> = emptyList(),
        placements: List<ColonyPlacement> = emptyList(),
        today: LocalDate = summer,
        seasons: SeasonIntervals = SeasonIntervals.DEFAULT,
    ) = DueDateCalculator.nextInspectionDue(colony, inspections, placements, seasons, today)

    @Test
    fun `RM-01 due date is the latest inspection plus the colony's own interval`() {
        val inspections = listOf(inspection("2026-06-10"), inspection("2026-05-20"))

        assertEquals(LocalDate.parse("2026-06-20"), due(colony.copy(inspectionIntervalDays = 10), inspections))
    }

    @Test
    fun `RM-42 a skip counts like an inspection on that day`() {
        val skipped = colony.copy(inspectionSkippedOn = LocalDate.parse("2026-06-14"))

        assertEquals(LocalDate.parse("2026-06-21"), due(skipped, listOf(inspection("2026-06-01"))))
    }

    @Test
    fun `RM-42 an inspection after the skip counts, a skip after the inspection counts`() {
        val skipped = colony.copy(inspectionSkippedOn = LocalDate.parse("2026-06-05"))

        assertEquals(LocalDate.parse("2026-06-17"), due(skipped, listOf(inspection("2026-06-10"))))
        assertEquals(LocalDate.parse("2026-06-12"), due(skipped, listOf(inspection("2026-06-01"))))
    }

    @Test
    fun `RM-42 a skip counts without any inspection or placement`() {
        assertEquals(LocalDate.parse("2026-06-22"), due(colony.copy(inspectionSkippedOn = LocalDate.parse("2026-06-15"))))
    }

    @Test
    fun `RM-42 a skip does not give a due date to a colony that is not active`() {
        assertNull(due(colony.copy(status = ColonyStatus.DEAD, inspectionSkippedOn = LocalDate.parse("2026-06-15"))))
    }

    @Test
    fun `RM-42 RM-41 a skip in the autumn is moved to the end of the winter rest`() {
        val skipped = colony.copy(inspectionSkippedOn = LocalDate.parse("2026-10-30"))

        assertEquals(LocalDate.parse("2027-02-28"), due(skipped, today = LocalDate.parse("2026-10-30")))
    }

    @Test
    fun `RM-01 without an own interval the season default is used`() {
        assertEquals(LocalDate.parse("2026-06-17"), due(inspections = listOf(inspection("2026-06-10"))))
    }

    @Test
    fun `RM-01 inspections of other colonies and deleted inspections are ignored`() {
        val deleted = inspection("2026-06-12").let { it.copy(meta = it.meta.delete(Instant.parse("2026-06-13T08:00:00Z"), TEST_DEVICE)) }
        val other = inspection("2026-06-14", colonyId = UUID.randomUUID())

        assertEquals(LocalDate.parse("2026-06-17"), due(inspections = listOf(inspection("2026-06-10"), deleted, other)))
    }

    @Test
    fun `RM-02 without any inspection the first placement plus the interval is used`() {
        val placements = listOf(placement("2026-06-01"), placement("2026-05-01", "2026-06-01"))

        assertEquals(LocalDate.parse("2026-05-08"), due(placements = placements))
    }

    @Test
    fun `RM-02 without inspection and placement there is no due date`() {
        assertNull(due())
    }

    @Test
    fun `RM-03 the season default for today applies and shifts at a season change`() {
        val inspections = listOf(inspection("2026-07-25"))

        assertEquals(LocalDate.parse("2026-08-01"), due(inspections = inspections, today = LocalDate.parse("2026-07-31")))
        assertEquals(LocalDate.parse("2026-08-08"), due(inspections = inspections, today = LocalDate.parse("2026-08-01")))
    }

    @Test
    fun `RM-03 edited season settings are used`() {
        val seasons = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(1, 1), 21)))

        assertEquals(LocalDate.parse("2026-11-01"), due(inspections = listOf(inspection("2026-10-11")), today = autumn, seasons = seasons))
    }

    @ParameterizedTest
    @EnumSource(value = ColonyStatus::class, names = ["ACTIVE"], mode = EnumSource.Mode.EXCLUDE)
    fun `RM-04 only active colonies get a due date`(status: ColonyStatus) {
        assertNull(due(colony.copy(status = status), inspections = listOf(inspection("2026-06-10"))))
    }

    @Test
    fun `RM-05 the due date is not stored on the colony`() {
        val fields = Colony::class.java.declaredFields.map { it.name.lowercase() }

        assertTrue(fields.none { "due" in it }, "Colony fields: $fields")
    }

    private fun treatment(date: String, endDate: String? = null, withdrawalDays: Int) =
        Treatment(testMeta(), colony.meta.id, LocalDate.parse(date), endDate?.let(LocalDate::parse), product = "Oxalsäure", withdrawalDays = withdrawalDays)

    @Test
    fun `RM-12 withdrawal ends at the end date plus the withdrawal days`() {
        assertEquals(LocalDate.parse("2026-08-31"), DueDateCalculator.withdrawalEnd(treatment("2026-08-01", "2026-08-21", 10)))
    }

    @Test
    fun `RM-12 without an end date the withdrawal is counted from the start date`() {
        assertEquals(LocalDate.parse("2026-08-11"), DueDateCalculator.withdrawalEnd(treatment("2026-08-01", withdrawalDays = 10)))
        assertEquals(LocalDate.parse("2026-08-01"), DueDateCalculator.withdrawalEnd(treatment("2026-08-01", withdrawalDays = 0)))
    }

    @Test
    fun `RM-12 the withdrawal end is not stored on the treatment`() {
        val fields = Treatment::class.java.declaredFields.map { it.name.lowercase() }

        assertTrue(fields.none { "withdrawalend" in it }, "Treatment fields: $fields")
    }

    @Test
    fun `RM-13 the withdrawal period is active until its end, the latest end counts`() {
        val treatments = listOf(treatment("2026-08-01", withdrawalDays = 10), treatment("2026-08-05", withdrawalDays = 20))

        assertEquals(LocalDate.parse("2026-08-25"), DueDateCalculator.withdrawalActiveUntil(treatments, LocalDate.parse("2026-08-12")))
        assertEquals(LocalDate.parse("2026-08-25"), DueDateCalculator.withdrawalActiveUntil(treatments, LocalDate.parse("2026-08-24")))
        assertNull(DueDateCalculator.withdrawalActiveUntil(treatments, LocalDate.parse("2026-08-25")))
        assertNull(DueDateCalculator.withdrawalActiveUntil(emptyList(), summer))
    }

    @Test
    fun `RM-41 a due date in the winter rest moves to its last day, also with an own interval, one before it stays`() {
        val late = listOf(inspection("2026-10-25"))

        assertEquals(LocalDate.parse("2027-02-28"), due(inspections = late, today = autumn))
        assertEquals(LocalDate.parse("2027-02-28"), due(colony.copy(inspectionIntervalDays = 10), late, today = autumn))
        assertEquals(LocalDate.parse("2026-10-24"), due(inspections = listOf(inspection("2026-10-10")), today = autumn))
    }

    @Test
    fun `RM-41 an inspection in the winter rest is next due at its end`() {
        val today = LocalDate.parse("2026-12-10")

        assertEquals(LocalDate.parse("2027-02-28"), due(inspections = listOf(inspection("2026-12-05")), today = today))
    }
}
