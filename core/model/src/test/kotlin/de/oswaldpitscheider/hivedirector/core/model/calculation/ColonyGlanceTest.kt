package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class ColonyGlanceTest {

    private val today = LocalDate.parse("2026-11-01")
    private val linde = Colony(testMeta(), name = "Linde", inspectionIntervalDays = 10)
    private val other = Colony(testMeta(), name = "Akazie")
    private val hive = UUID.fromString("00000000-0000-0000-0000-0000000000a1")

    private fun inspection(colony: Colony, date: String, strength: Int? = null, deleted: Boolean = false) =
        Inspection(testMeta().let { if (deleted) it.copy(deletedAt = it.updatedAt) else it }, colonyId = colony.meta.id, date = LocalDate.parse(date), strength = strength?.let(::Scale1to5))

    private fun glance(colony: Colony = linde, inspections: List<Inspection> = emptyList(), treatments: List<Treatment> = emptyList(), placements: List<ColonyPlacement> = emptyList()) =
        ColonyGlances.of(colony, inspections, placements, treatments, NO_REST, today)

    @Test
    fun `LF-04 the latest inspection of the colony gives the date and the strength`() {
        val inspections = listOf(
            inspection(linde, "2026-10-20", strength = 2),
            inspection(linde, "2026-10-28", strength = 4),
            inspection(linde, "2026-10-30", strength = 5, deleted = true),
            inspection(other, "2026-10-31", strength = 1),
        )

        val result = glance(inspections = inspections)

        assertEquals(LocalDate.parse("2026-10-28"), result.latestInspection)
        assertEquals(4, result.latestStrength)
    }

    @Test
    fun `LF-04 without inspections there is no date and no strength`() {
        val result = glance()

        assertEquals(null, result.latestInspection)
        assertEquals(null, result.latestStrength)
    }

    @Test
    fun `LF-04 the strength is missing when the latest inspection did not assess it`() {
        val result = glance(inspections = listOf(inspection(linde, "2026-10-20", strength = 3), inspection(linde, "2026-10-28")))

        assertEquals(null, result.latestStrength)
    }

    @Test
    fun `LF-05 the glance carries the active withdrawal period and the next inspection due date`() {
        val treatment = Treatment(testMeta(), colonyId = linde.meta.id, date = LocalDate.parse("2026-10-29"), product = "Oxalsäure", withdrawalDays = 14)
        val otherTreatment = Treatment(testMeta(), colonyId = other.meta.id, date = LocalDate.parse("2026-10-30"), product = "Oxalsäure", withdrawalDays = 30)

        val result = glance(inspections = listOf(inspection(linde, "2026-10-28")), treatments = listOf(treatment, otherTreatment))

        assertEquals(LocalDate.parse("2026-11-12"), result.withdrawalUntil)
        assertEquals(LocalDate.parse("2026-11-07"), result.nextInspection)
    }

    @Test
    fun `LF-05 colonies that are not active have no next inspection`() {
        val sold = linde.copy(status = ColonyStatus.SOLD)

        assertEquals(null, glance(colony = sold, inspections = listOf(inspection(sold, "2026-10-28"))).nextInspection)
    }

    private companion object {
        /** The glance in November without the winter rest of the default (RM-41), which RM-41 tests cover. */
        val NO_REST = SeasonIntervals(listOf(SeasonPeriod(java.time.MonthDay.of(1, 1), 14)))
    }
}
