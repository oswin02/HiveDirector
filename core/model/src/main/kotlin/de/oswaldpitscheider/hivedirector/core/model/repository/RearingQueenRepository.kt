package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Queen
import java.util.UUID

/** Makes the new queens of a rearing series (RS-17, RS-18, RS-32). "Today" is the device's local date. */
interface RearingQueenRepository {
    /** RS-17: [count] queens of the series, all or none; they head no colony. */
    suspend fun create(seriesId: UUID, count: Int): WriteResult<List<Queen>>

    /** RS-18: one queen for a mating nuc with the outcome laying that has none yet, linked to the nuc; [notes] name it. */
    suspend fun createForNuc(cellId: UUID, notes: String): WriteResult<Queen>

    /**
     * RS-32: one queen for the active colony formed with a queen cell of a series, while it has no queen; she heads it from
     * the later of the day of the formation and day 12 after grafting, or from today if that is still ahead.
     */
    suspend fun createForColony(colonyId: UUID): WriteResult<Queen>
}
