package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/** RS-23: the mating stations typed by the beekeeper. */
class RoomMatingStationRepository @Inject constructor(db: HiveDirectorDatabase) : MatingStationRepository {
    private val stations = db.matingStationDao()

    override fun observeAll(): Flow<List<MatingStation>> = stations.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<MatingStation?> = stations.observeLive(id).map { it?.toDomain() }
}
