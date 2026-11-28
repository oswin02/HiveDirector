package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate

/** What one apiary needs (LO-04, AM-05). */
data class ApiarySummary(
    val apiary: Apiary,
    val activeColonies: Int,
    val overdueInspections: Int,
    val runningWithdrawals: Int,
    /** AM-05: open tasks of the apiary and of its active colonies. */
    val openTasks: Int,
)

/** The summaries of the apiaries, shared by the apiary overview and the map. */
object ApiarySummaries {
    fun build(
        apiaries: List<Apiary>,
        hives: List<Hive>,
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        tasks: List<Task>,
        seasons: SeasonIntervals,
        today: LocalDate,
    ): List<ApiarySummary> {
        val records = RecordsByColony(inspections, placements, treatments)
        val apiaryOfHive = hives.associate { it.meta.id to it.apiaryId }
        // The active colonies of each apiary, through the hive of their open placement.
        val coloniesByApiary = colonies.filter { it.status == ColonyStatus.ACTIVE && !it.meta.isDeleted }.groupBy { colony ->
            Placements.currentHive(colony.meta.id, records.placements(colony.meta.id))?.let(apiaryOfHive::get)
        }
        val open = tasks.filter { it.doneAt == null && !it.meta.isDeleted }
        val tasksByApiary = open.mapNotNull { it.apiaryId }.groupingBy { it }.eachCount()
        val tasksByColony = open.mapNotNull { it.colonyId }.groupingBy { it }.eachCount()
        return apiaries.map { apiary ->
            val active = coloniesByApiary[apiary.meta.id].orEmpty()
            ApiarySummary(
                apiary = apiary,
                activeColonies = active.size,
                overdueInspections = active.count { colony ->
                    val id = colony.meta.id
                    DueDateCalculator.nextInspectionDue(colony, records.inspections(id), records.placements(id), seasons, today)?.isBefore(today) == true
                },
                runningWithdrawals = active.count { DueDateCalculator.withdrawalActiveUntil(records.treatments(it.meta.id), today) != null },
                openTasks = (tasksByApiary[apiary.meta.id] ?: 0) + active.sumOf { tasksByColony[it.meta.id] ?: 0 },
            )
        }
    }
}
