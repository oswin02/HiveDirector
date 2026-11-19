package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class DueItemsTest {

    private val today = LocalDate.parse("2026-06-15")
    private val linde = Colony(testMeta(), name = "Linde", inspectionIntervalDays = 7)
    private val akazie = Colony(testMeta(), name = "Akazie", inspectionIntervalDays = 7)
    private val sold = Colony(testMeta(), name = "Verkauft", status = ColonyStatus.SOLD, inspectionIntervalDays = 7)

    private fun inspection(colony: Colony, date: String) = Inspection(testMeta(), colonyId = colony.meta.id, date = LocalDate.parse(date))

    private fun treatment(colony: Colony, date: String, days: Int) =
        Treatment(testMeta(), colony.meta.id, LocalDate.parse(date), product = "Oxalsäure", withdrawalDays = days)

    private fun task(title: String, due: String, colony: Colony? = null, done: Boolean = false) =
        Task(testMeta(), colony?.meta?.id, LocalDate.parse(due), title, doneAt = if (done) Instant.parse("2026-06-01T08:00:00Z") else null)

    private fun assessment(colony: Colony, year: Int, wintering: Pair<Int?, Int?>, deleted: Boolean = false) =
        BreedingAssessment(
            if (deleted) testMeta().delete(Instant.parse("2026-06-01T08:00:00Z"), java.util.UUID(0, 1)) else testMeta(),
            colony.meta.id, year, winteringIn = wintering.first, winteringOut = wintering.second,
        )

    private fun items(
        inspections: List<Inspection> = emptyList(),
        treatments: List<Treatment> = emptyList(),
        tasks: List<Task> = emptyList(),
        assessments: List<BreedingAssessment> = emptyList(),
    ) = DueItems.list(listOf(linde, akazie, sold), emptyList(), inspections, treatments, tasks, SeasonIntervals.DEFAULT, today, assessments)

    @Test
    fun `RM-37 inspections, withdrawal ends and open tasks sorted by date, overdue first`() {
        val list = items(
            inspections = listOf(inspection(linde, "2026-06-01"), inspection(akazie, "2026-06-12"), inspection(sold, "2026-06-01")),
            treatments = listOf(treatment(akazie, "2026-06-10", 20)),
            tasks = listOf(task("Honigraum", "2026-06-16", akazie), task("Gläser", "2026-12-01")),
        )

        assertEquals(
            listOf(
                DueItem.InspectionDue(linde, LocalDate.parse("2026-06-08")),
                DueItem.TaskDue(task = list[1].let { (it as DueItem.TaskDue).task }, colony = akazie),
                DueItem.InspectionDue(akazie, LocalDate.parse("2026-06-19")),
                DueItem.WithdrawalEnds(treatment = (list[3] as DueItem.WithdrawalEnds).treatment, colony = akazie, date = LocalDate.parse("2026-06-30")),
                DueItem.TaskDue(task = (list[4] as DueItem.TaskDue).task, colony = null),
            ),
            list,
        )
        assertEquals(listOf("Honigraum", "Gläser"), list.filterIsInstance<DueItem.TaskDue>().map { it.task.title })
    }

    @Test
    fun `RM-37 a withdrawal end is listed until its day, done tasks are not listed`() {
        val endsToday = treatment(linde, "2026-06-05", 10)
        val ended = treatment(linde, "2026-06-01", 10)

        val list = items(treatments = listOf(endsToday, ended), tasks = listOf(task("Erledigt", "2026-06-10", done = true)))

        assertEquals(listOf(DueItem.WithdrawalEnds(endsToday, linde, today)), list)
    }

    @Test
    fun `RM-37 items of the same day keep a stable order`() {
        val list = items(
            inspections = listOf(inspection(linde, "2026-06-08"), inspection(akazie, "2026-06-08")),
            tasks = listOf(task("B", "2026-06-15"), task("A", "2026-06-15")),
        )

        assertEquals(
            listOf("Akazie", "Linde", "A", "B"),
            list.map { if (it is DueItem.TaskDue) it.task.title else it.colony!!.name },
        )
    }

    @Test
    fun `WA-04 limited to mine, the tasks of others are left out, everything else stays`() {
        val me = java.util.UUID.randomUUID()
        val mine = task("Mine", "2026-06-16").copy(personId = me)
        val anyone = task("Anyone", "2026-06-16")
        val others = task("Others", "2026-06-16").copy(personId = java.util.UUID.randomUUID())
        val all = items(inspections = listOf(inspection(linde, "2026-06-01")), tasks = listOf(mine, anyone, others))

        val shown = DueItems.mine(all, me)

        assertEquals(all.filterNot { it is DueItem.TaskDue && it.task == others }, shown)
        assertEquals(listOf(anyone), DueItems.mine(all, null).filterIsInstance<DueItem.TaskDue>().map { it.task })
    }

    @Test
    fun `RM-40 an assessment with an in-wintering and no out-wintering is due on 1 March of the next year, overdue once it has passed`() {
        val overdue = assessment(linde, 2025, 9 to null)
        val coming = assessment(akazie, 2026, 8 to null)

        val list = items(assessments = listOf(coming, overdue)).filterIsInstance<DueItem.OutWinteringOpen>()

        assertEquals(
            listOf(DueItem.OutWinteringOpen(overdue, linde), DueItem.OutWinteringOpen(coming, akazie)),
            list,
        )
        assertEquals(listOf(LocalDate.parse("2026-03-01"), LocalDate.parse("2027-03-01")), list.map { it.date })
    }

    @Test
    fun `RM-40 no item for an entered out-wintering, a missing in-wintering, an inactive colony or a deleted assessment`() {
        val list = items(
            assessments = listOf(
                assessment(linde, 2024, 9 to 7),
                assessment(linde, 2025, null to null),
                assessment(sold, 2025, 9 to null),
                assessment(akazie, 2025, 9 to null, deleted = true),
            ),
        )

        assertEquals(emptyList<DueItem>(), list.filterIsInstance<DueItem.OutWinteringOpen>())
    }

    @Test
    fun `RM-40 the open out-wintering is sorted among the others by its date and stays when only my tasks are shown`() {
        val open = assessment(linde, 2025, 9 to null)

        val list = items(inspections = listOf(inspection(akazie, "2026-06-12")), assessments = listOf(open))

        assertEquals(listOf(DueItem.OutWinteringOpen(open, linde), DueItem.InspectionDue(akazie, LocalDate.parse("2026-06-19"))), list)
        assertEquals(list, DueItems.mine(list, java.util.UUID(0, 5)))
    }
}
