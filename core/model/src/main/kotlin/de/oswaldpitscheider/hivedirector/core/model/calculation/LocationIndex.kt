package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import java.time.LocalDate
import java.util.UUID

/**
 * Where colonies and hives were on a date, like [Placements.hiveOn] and [HiveStays.apiaryOn], but looked up by colony and
 * hive instead of scanning every record each time; for the evaluations, which ask for thousands of colonies (EV-12).
 */
class LocationIndex(placements: List<ColonyPlacement>, stays: List<HiveStay>) {
    private val placementsOfColony = placements.filterNot { it.meta.isDeleted }.groupBy { it.colonyId }
    private val staysOfHive = stays.filterNot { it.meta.isDeleted }.groupBy { it.hiveId }

    /** The hive the colony lived in on [date]; on a move day the newer placement applies. */
    fun hiveOn(colonyId: UUID, date: LocalDate): UUID? =
        placementsOfColony[colonyId].orEmpty().filter { it.from <= date && (it.to == null || date <= it.to) }.maxByOrNull { it.from }?.hiveId

    /** The apiary the hive stood at on [date]. */
    fun apiaryOn(hiveId: UUID, date: LocalDate): UUID? =
        staysOfHive[hiveId].orEmpty().filter { it.from <= date && (it.to == null || date <= it.to) }.maxByOrNull { it.from }?.apiaryId

    /** WA-14: the apiary where the colony's hive stood on [date]. */
    fun apiaryOfColony(colonyId: UUID, date: LocalDate): UUID? = hiveOn(colonyId, date)?.let { apiaryOn(it, date) }

    /** The end of the colony's latest placement; null when none, [LocalDate.MAX] while it is open. */
    fun lastEnd(colonyId: UUID): LocalDate? = placementsOfColony[colonyId]?.maxWithOrNull(compareBy({ it.to ?: LocalDate.MAX }, { it.from }))?.let { it.to ?: LocalDate.MAX }
}
