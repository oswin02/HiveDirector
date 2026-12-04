package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import java.time.LocalDate
import java.util.UUID

/** A running series that uses a hive as a mating nuc. */
data class NucSeries(val id: UUID, val name: String)

/** RS-33: the names of the series a hive is a mating nuc of, in one text, or null. */
fun List<NucSeries>?.seriesNames(): String? = this?.joinToString(", ") { it.name }

/** Rules about the mating nucs of rearing series (RS-14, RS-15, RS-33). */
object MatingNucs {
    /** RS-14: whether one of [cells] is in the hive [hiveId]. */
    fun usesHive(cells: List<RearingCell>, hiveId: UUID): Boolean = cells.any { it.hiveId == hiveId }

    /** RS-14: whether one of [cells] has the free number [label]. */
    fun usesNumber(cells: List<RearingCell>, label: String): Boolean = cells.any { sameNumber(label, it.label) }

    /** Two free numbers are the same without regard to case. */
    fun sameNumber(label: String, other: String?): Boolean = label.equals(other, ignoreCase = true)

    /**
     * RS-15, RS-33: for each hive the running series (RS-02) that list it as a mating nuc, newest day of grafting first.
     * [withOpenTasks] are the series that have an open task.
     */
    fun runningByHive(series: List<RearingSeries>, cells: List<RearingCell>, withOpenTasks: Set<UUID>, today: LocalDate): Map<UUID, List<NucSeries>> {
        val running = series.filter { RearingSchedule.isRunning(it, it.meta.id in withOpenTasks, today) }.sortedByDescending { it.graftDate }
        return running.flatMap { one -> cells.filter { it.seriesId == one.meta.id }.mapNotNull { it.hiveId }.distinct().map { it to NucSeries(one.meta.id, one.name) } }
            .groupBy({ it.first }, { it.second })
    }
}
