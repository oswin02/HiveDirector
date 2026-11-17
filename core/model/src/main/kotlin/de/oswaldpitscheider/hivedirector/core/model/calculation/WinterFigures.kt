package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import java.time.LocalDate
import java.util.UUID

/** The counts of one winter, of the operation or of one apiary. */
data class WinterCounts(val intoWinter: Int, val losses: Int, val merged: Int) {
    /** Losses per thousand colonies that went into the winter, rounded; null without colonies. */
    val lossPermille: Int? get() = if (intoWinter == 0) null else (losses * 1000.0 / intoWinter).let { Math.round(it).toInt() }
}

data class ApiaryWinter(val apiaryId: UUID?, val intoWinter: Int, val losses: Int, val merged: Int) {
    val lossPermille: Int? get() = WinterCounts(intoWinter, losses, merged).lossPermille
}

data class Winter(val intoWinter: Int, val losses: Int, val merged: Int, val perApiary: List<ApiaryWinter>) {
    val lossPermille: Int? get() = WinterCounts(intoWinter, losses, merged).lossPermille
}

/** EV-03: the winter from 1 November of the year before to 31 March of the chosen year. */
object WinterFigures {
    fun of(year: Int, colonies: List<Colony>, placements: List<ColonyPlacement>, stays: List<HiveStay>): Winter {
        val start = LocalDate.of(year - 1, 11, 1)
        val end = LocalDate.of(year, 3, 31)
        val live = placements.filterNot { it.meta.isDeleted }
        val rows = colonies.filterNot { it.meta.isDeleted }.mapNotNull { colony ->
            val id = colony.meta.id
            if (Placements.hiveOn(id, start, placements) == null) return@mapNotNull null
            val last = live.filter { it.colonyId == id }.maxWithOrNull(compareBy({ it.to ?: LocalDate.MAX }, { it.from }))
            val endedInWinter = last?.to?.let { it >= start && it <= end } == true
            val kind = when {
                endedInWinter && (colony.status == ColonyStatus.DEAD || colony.status == ColonyStatus.ABSCONDED) -> Kind.LOSS
                endedInWinter && colony.status == ColonyStatus.MERGED -> Kind.MERGED
                else -> Kind.NONE
            }
            HiveStays.apiaryOfColony(id, start, placements, stays) to kind
        }
        val perApiary = rows.groupBy({ it.first }, { it.second }).map { (apiary, kinds) ->
            ApiaryWinter(apiary, kinds.size, kinds.count { it == Kind.LOSS }, kinds.count { it == Kind.MERGED })
        }.sortedWith(compareByDescending<ApiaryWinter> { it.intoWinter })
        return Winter(rows.size, rows.count { it.second == Kind.LOSS }, rows.count { it.second == Kind.MERGED }, perApiary)
    }

    /** EV-03: the loss rate (per thousand) of each winter of [years], for the line chart. */
    fun series(years: IntRange, colonies: List<Colony>, placements: List<ColonyPlacement>, stays: List<HiveStay>): Map<Int, Int?> =
        years.associateWith { of(it, colonies, placements, stays).lossPermille }

    private enum class Kind { LOSS, MERGED, NONE }
}
