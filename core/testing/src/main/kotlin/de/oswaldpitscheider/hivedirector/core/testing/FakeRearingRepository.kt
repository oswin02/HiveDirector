package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory series, mating nucs and tasks of series, ordered like the database. */
class FakeRearingRepository : RearingRepository {
    val series = MutableStateFlow<List<RearingSeries>>(emptyList())
    val cells = MutableStateFlow<List<RearingCell>>(emptyList())
    val tasks = MutableStateFlow<List<Task>>(emptyList())

    override fun observeSeries(): Flow<List<RearingSeries>> =
        series.map { list -> list.sortedWith(compareByDescending<RearingSeries> { it.graftDate }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }) }

    override fun observeSeries(id: UUID): Flow<RearingSeries?> = series.map { list -> list.find { it.meta.id == id } }

    override fun observeCells(seriesId: UUID): Flow<List<RearingCell>> = observeAllCells().map { list -> list.filter { it.seriesId == seriesId } }

    override fun observeAllCells(): Flow<List<RearingCell>> =
        combine(series, cells) { all, list -> list.filter { cell -> all.any { it.meta.id == cell.seriesId } } }

    override fun observeTasks(seriesId: UUID): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.rearingSeriesId == seriesId }.sortedWith(compareBy({ it.dueDate }, { it.title })) }
}

/** In-memory mating stations, by name. */
class FakeMatingStationRepository : MatingStationRepository {
    val stations = MutableStateFlow<List<MatingStation>>(emptyList())

    override fun observeAll(): Flow<List<MatingStation>> = stations.map { list -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }) }

    override fun observe(id: UUID): Flow<MatingStation?> = stations.map { list -> list.find { it.meta.id == id } }
}
