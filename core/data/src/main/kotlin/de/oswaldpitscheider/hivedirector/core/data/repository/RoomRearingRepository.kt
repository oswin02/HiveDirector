package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/** RS-01, RS-14: the rearing series, their mating nucs and their tasks. */
class RoomRearingRepository @Inject constructor(db: HiveDirectorDatabase) : RearingRepository {
    private val rearing = db.rearingDao()

    override fun observeSeries(): Flow<List<RearingSeries>> = rearing.observeSeries().map { rows -> rows.map { it.toDomain() } }

    override fun observeSeries(id: UUID): Flow<RearingSeries?> = rearing.observeSeriesLive(id).map { it?.toDomain() }

    override fun observeCells(seriesId: UUID): Flow<List<RearingCell>> = rearing.observeCells(seriesId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllCells(): Flow<List<RearingCell>> = rearing.observeAllCells().map { rows -> rows.map { it.toDomain() } }

    override fun observeTasks(seriesId: UUID): Flow<List<Task>> = rearing.observeTasks(seriesId).map { rows -> rows.map { it.toDomain() } }
}
