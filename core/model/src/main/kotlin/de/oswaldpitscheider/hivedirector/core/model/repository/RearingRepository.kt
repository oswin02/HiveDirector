package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Rearing series and their mating nucs (RS-01, RS-14, ADR 0112). Reads return live records; a mating nuc only while its
 * series is live (RS-08, RS-21).
 */
interface RearingRepository {
    /** RS-03: all live series, newest day of grafting first, then by name. */
    fun observeSeries(): Flow<List<RearingSeries>>

    fun observeSeries(id: UUID): Flow<RearingSeries?>

    /** RS-14: the mating nucs of a series, in the order they were added. */
    fun observeCells(seriesId: UUID): Flow<List<RearingCell>>

    /** RS-15, RS-33: the mating nucs of all live series, e.g. to find the series of a hive. */
    fun observeAllCells(): Flow<List<RearingCell>>

    /** RS-04: the live tasks of a series, by due date; those of a deleted colony are hidden like any task. */
    fun observeTasks(seriesId: UUID): Flow<List<Task>>
}
