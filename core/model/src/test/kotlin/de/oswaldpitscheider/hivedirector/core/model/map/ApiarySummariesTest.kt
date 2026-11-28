package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiarySummaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ApiarySummariesTest {
    private val today = LocalDate.parse("2026-10-31")
    private val orchard = Apiary(testMeta(), "Obstwiese")
    private val forest = Apiary(testMeta(), "Waldrand")
    private val h1 = Hive(testMeta(), HiveNumber("V-1"), apiaryId = orchard.meta.id)
    private val h2 = Hive(testMeta(), HiveNumber("V-2"), apiaryId = orchard.meta.id)
    private val linde = Colony(testMeta(), "Linde", inspectionIntervalDays = 7)
    private val dead = Colony(testMeta(), "Tot", status = ColonyStatus.DEAD)

    private fun placed(colony: Colony, hive: Hive, to: String? = null) =
        ColonyPlacement(testMeta(), colony.meta.id, hive.meta.id, LocalDate.parse("2026-04-01"), to?.let(LocalDate::parse))

    private fun task(due: String, apiary: Apiary? = null, colony: Colony? = null, done: Boolean = false) = Task(
        testMeta(), colony?.meta?.id, LocalDate.parse(due), "T",
        doneAt = if (done) Instant.parse("2026-10-01T08:00:00Z") else null, apiaryId = apiary?.meta?.id,
    )

    private fun build(tasks: List<Task> = emptyList()) = ApiarySummaries.build(
        apiaries = listOf(orchard, forest),
        hives = listOf(h1, h2),
        colonies = listOf(linde, dead),
        placements = listOf(placed(linde, h1), placed(dead, h2, to = "2026-09-01")),
        inspections = listOf(Inspection(testMeta(), linde.meta.id, date = LocalDate.parse("2026-10-01"))),
        treatments = emptyList(),
        tasks = tasks,
        seasons = SeasonIntervals.DEFAULT,
        today = today,
    ).associateBy { it.apiary.name }

    @Test
    fun `AM-05 a summary counts the active colonies and overdue inspections`() {
        val orchardSummary = build().getValue("Obstwiese")
        assertEquals(1, orchardSummary.activeColonies)
        assertEquals(1, orchardSummary.overdueInspections)
        assertEquals(0, build().getValue("Waldrand").activeColonies)
    }

    @Test
    fun `AM-05 AM-06 open tasks of the apiary and of its colonies count, done and foreign ones do not`() {
        val summaries = build(
            listOf(
                task("2026-12-01", apiary = orchard),
                task("2026-10-01", colony = linde),
                task("2026-10-01", apiary = orchard, done = true),
                task("2026-10-01", colony = dead),
                task("2026-10-01"),
                task("2026-10-01", apiary = forest),
            ),
        )
        assertEquals(2, summaries.getValue("Obstwiese").openTasks)
        assertEquals(1, summaries.getValue("Waldrand").openTasks)
    }
}
