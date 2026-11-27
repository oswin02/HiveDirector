package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class DueSummaryTest {
    private val day = LocalDate.parse("2026-11-02")
    private val orchard = UUID.randomUUID()
    private val forest = UUID.randomUUID()
    private fun colony() = Colony(testMeta(), name = null)

    @Test
    fun `LO-11 the day's items are summed up, inspections with the number of their apiaries`() {
        val a = colony()
        val b = colony()
        val c = colony()
        val homeless = colony()
        val items = listOf(
            DueItem.InspectionDue(a, day),
            DueItem.InspectionDue(b, day),
            DueItem.InspectionDue(c, day),
            DueItem.InspectionDue(homeless, day),
            DueItem.WithdrawalEnds(Treatment(testMeta(), a.meta.id, day, product = "Oxalsäure", withdrawalDays = 0), a, day),
            DueItem.TaskDue(Task(testMeta(), dueDate = day, title = "Gläser"), null),
        )
        val apiaryOf = mapOf(a.meta.id to orchard, b.meta.id to orchard, c.meta.id to forest)

        assertEquals(DueSummary(inspections = 4, apiaries = 2, withdrawalEnds = 1, tasks = 1), DueSummary.of(items, apiaryOf))
    }

    @Test
    fun `RM-40 RM-38 the open out-winterings of the day are counted`() {
        val a = colony()
        val items = listOf(
            DueItem.OutWinteringOpen(BreedingAssessment(testMeta(), a.meta.id, 2025, winteringIn = 9), a),
            DueItem.OutWinteringOpen(BreedingAssessment(testMeta(), a.meta.id, 2024, winteringIn = 8), a),
            DueItem.TaskDue(Task(testMeta(), dueDate = day, title = "Gläser"), null),
        )

        val summary = DueSummary.of(items, emptyMap())

        assertEquals(DueSummary(inspections = 0, apiaries = 0, withdrawalEnds = 0, tasks = 1, outWinterings = 2), summary)
    }

    @Test
    fun `CA-05 the events that start on the day are counted with the items`() {
        val a = colony()
        val items = listOf(DueItem.InspectionDue(a, day))

        assertEquals(DueSummary(inspections = 1, apiaries = 1, withdrawalEnds = 0, tasks = 0, events = 2), DueSummary.of(items, mapOf(a.meta.id to orchard), events = 2))
        assertEquals(DueSummary(inspections = 0, apiaries = 0, withdrawalEnds = 0, tasks = 0, events = 1), DueSummary.of(emptyList(), emptyMap(), events = 1))
    }
}
