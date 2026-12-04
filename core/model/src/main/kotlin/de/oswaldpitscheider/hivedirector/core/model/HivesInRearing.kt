package de.oswaldpitscheider.hivedirector.core.model

import de.oswaldpitscheider.hivedirector.core.model.calculation.MatingNucs
import de.oswaldpitscheider.hivedirector.core.model.calculation.NucSeries
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

/**
 * RS-15, RS-33: the hives that are mating nucs of a running series, with those series. Rearing series are breeding
 * functions, so the simple view names none (RS-20, QN-17).
 */
class HivesInRearing(
    private val rearing: RearingRepository,
    private val tasks: TaskRepository,
    private val view: ViewMode,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) {
    fun observe(): Flow<Map<UUID, List<NucSeries>>> =
        combine(view.extended, rearing.observeSeries(), rearing.observeAllCells(), tasks.observeOpen()) { extended, series, cells, open ->
            if (!extended) return@combine emptyMap()
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            MatingNucs.runningByHive(series, cells, open.mapNotNull { it.rearingSeriesId }.toSet(), today)
        }
}
