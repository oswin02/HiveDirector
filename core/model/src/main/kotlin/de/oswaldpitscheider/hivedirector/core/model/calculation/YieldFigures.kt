package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import java.util.UUID

/** EV-02: the grams a colony gave in the year; [apiaryId] is where its hive stood on the batch date (WA-14), null for none. */
data class ColonyYield(val colonyId: UUID, val apiaryId: UUID?, val grams: Long)

data class ApiaryYield(val apiaryId: UUID?, val grams: Long, val colonies: Int) {
    val averageGrams: Long get() = if (colonies == 0) 0 else grams / colonies
}

/** EV-02: [totalGrams] includes entries without a colony; the other figures count the entries with a colony only. */
data class Yield(val totalGrams: Long, val perColony: List<ColonyYield>, val perApiary: List<ApiaryYield>) {
    /** The average per colony with at least one entry; null without any. */
    val averagePerColonyGrams: Long? get() = perColony.takeIf { it.isNotEmpty() }?.let { list -> list.sumOf { it.grams } / list.size }
}

/** EV-02: the yield of a year, calculated from the harvest entries of the batches dated in it. */
object YieldFigures {
    fun of(year: Int, batches: List<HarvestBatch>, entries: List<HarvestEntry>, placements: List<ColonyPlacement>, stays: List<HiveStay>): Yield {
        val index = LocationIndex(placements, stays)
        val dates = batches.filter { !it.meta.isDeleted && it.date.year == year }.associate { it.meta.id to it.date }
        val own = entries.filter { !it.meta.isDeleted && it.batchId in dates }
        val perColony = own.filter { it.colonyId != null }
            .groupBy { it.colonyId!! }
            .map { (colony, list) ->
                // A colony may have been moved between batches; the apiary of its latest batch date is shown.
                val date = list.maxOf { dates.getValue(it.batchId) }
                ColonyYield(colony, index.apiaryOfColony(colony, date), list.sumOf { it.amount.value.toLong() })
            }
            .sortedByDescending { it.grams }
        val perApiary = perColony.groupBy { it.apiaryId }
            .map { (apiary, list) -> ApiaryYield(apiary, list.sumOf { it.grams }, list.size) }
            .sortedByDescending { it.grams }
        return Yield(own.sumOf { it.amount.value.toLong() }, perColony, perApiary)
    }

    /** EV-02: the total of the operation per year, for the chart over the last years. */
    fun totalsByYear(years: IntRange, batches: List<HarvestBatch>, entries: List<HarvestEntry>): Map<Int, Long> =
        years.associateWith { year -> of(year, batches, entries, emptyList(), emptyList()).totalGrams }
}
