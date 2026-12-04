package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Mating stations typed by the beekeeper (RS-23, ADR 0113). Reads return live stations. */
interface MatingStationRepository {
    /** RS-23: all live stations, by name. */
    fun observeAll(): Flow<List<MatingStation>>

    fun observe(id: UUID): Flow<MatingStation?>
}
