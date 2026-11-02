package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

/** WA-14: names the apiary where a colony's hive stood on a date, for records shown with their apiary. */
class ApiaryOnDate(private val placements: List<ColonyPlacement>, private val stays: List<HiveStay>, apiaries: List<Apiary>) {
    private val names = apiaries.associate { it.meta.id to it.name }

    /** Null when the colony had no hive then, the hive stood at no apiary, or the apiary was deleted. */
    fun of(colonyId: UUID, date: LocalDate): String? = HiveStays.apiaryOfColony(colonyId, date, placements, stays)?.let(names::get)

    companion object {
        fun observe(placements: Flow<List<ColonyPlacement>>, stays: Flow<List<HiveStay>>, apiaries: Flow<List<Apiary>>): Flow<ApiaryOnDate> =
            combine(placements, stays, apiaries, ::ApiaryOnDate)
    }
}
