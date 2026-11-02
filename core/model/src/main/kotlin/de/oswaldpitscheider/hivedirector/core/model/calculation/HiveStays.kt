package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID

/** Where hives stand, calculated from their stays (WA-11–WA-15, ADR 0037). Deleted stays are ignored. */
object HiveStays {
    /** WA-11: the apiary of the hive's open stay, or null. */
    fun currentApiary(hiveId: UUID, stays: List<HiveStay>): UUID? = open(hiveId, stays)?.apiaryId

    /** WA-11: the apiary the hive stood at on [date]; on a move day the new stay applies, as for placements (IN-06). */
    fun apiaryOn(hiveId: UUID, date: LocalDate, stays: List<HiveStay>): UUID? =
        stays.live().filter { it.hiveId == hiveId && it.from <= date && (it.to == null || date <= it.to) }.maxByOrNull { it.from }?.apiaryId

    /** WA-14: the apiary where the colony's hive stood on [date]. */
    fun apiaryOfColony(colonyId: UUID, date: LocalDate, placements: List<ColonyPlacement>, stays: List<HiveStay>): UUID? =
        Placements.hiveOn(colonyId, date, placements)?.let { apiaryOn(it, date, stays) }

    sealed interface Migration {
        /** [closed]: the open stays, ended on the day; [started]: the hives that get a new stay at the target. */
        data class Planned(val closed: List<HiveStay>, val started: List<UUID>) : Migration

        data class Rejected(val error: ValidationError) : Migration
    }

    /**
     * WA-12: moves [hiveIds] to [target] on [date]. Hives standing at the target already are left as they are.
     * Either every hive can move or none does: a date in the future or before an open stay began rejects it all.
     */
    fun migrate(hiveIds: List<UUID>, target: UUID, date: LocalDate, today: LocalDate, stays: List<HiveStay>): Migration {
        if (date.isAfter(today)) return Migration.Rejected(ValidationError.DATE_IN_FUTURE)
        val moving = hiveIds.distinct().filter { currentApiary(it, stays) != target }
        val open = moving.mapNotNull { open(it, stays) }
        // The old and the new stay may share the move day (WA-11), so only a start after the date overlaps.
        if (open.any { it.from.isAfter(date) }) return Migration.Rejected(ValidationError.STAY_OVERLAPS)
        return Migration.Planned(closed = open.map { it.copy(to = date) }, started = moving)
    }

    /**
     * WA-15: the apiary the hives came from, when every one of them started its open stay on the same day and its
     * stay before ended that day at the same apiary; otherwise null.
     */
    fun backTo(hiveIds: List<UUID>, stays: List<HiveStay>): UUID? {
        val origins = hiveIds.distinct().map { hive ->
            val open = open(hive, stays) ?: return null
            val before = stays.live().filter { it.hiveId == hive && it.to == open.from && it.meta.id != open.meta.id }.maxByOrNull { it.from }
                ?: return null
            open.from to before.apiaryId
        }
        return origins.distinct().singleOrNull()?.second
    }

    /**
     * The id of the stay that takes over a hive's apiary from before stays existed (database version 3, sync format 2).
     * Derived from the hive, so every device that converts the same hive gives the stay the same id.
     */
    fun convertedStayId(hiveId: UUID): UUID = UUID.nameUUIDFromBytes("hivedirector-stay:$hiveId".toByteArray())

    private fun open(hiveId: UUID, stays: List<HiveStay>): HiveStay? =
        stays.live().filter { it.hiveId == hiveId && it.to == null }.maxByOrNull { it.from }

    private fun List<HiveStay>.live() = filterNot { it.meta.isDeleted }
}
