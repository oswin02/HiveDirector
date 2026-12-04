package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationVisit
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** RS-06: the title and notes of the task of a step, in the language of the app when it is made. */
data class RearingTaskText(val title: String, val notes: String)

/** RS-06: the texts of the tasks of the series named [seriesName]; a task at a mating station has the notes of its [visit] (RS-28). */
fun interface RearingTaskTexts {
    fun of(step: RearingStep, seriesName: String, visit: StationVisit?): RearingTaskText
}

/** RS-06: a new series with what its tasks need: their texts and the person of this device. */
data class RearingSeriesRequest(val series: RearingSeriesInput, val texts: RearingTaskTexts, val personId: UUID?)

/** RS-07: a changed series and the number of its tasks that changed with it. */
data class RearingUpdate(val series: RearingSeries, val changedTasks: Int)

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

    /** RS-06, RS-27: saves the series with the copies of its station and the tasks of its steps in one transaction. */
    suspend fun create(request: RearingSeriesRequest): WriteResult<RearingSeries>

    /**
     * RS-07: saves the series and moves its open tasks, those at a mating station by its days (RS-28). The cancel date stays,
     * as do counts the input does not name, and the steps unless a station is named or removed (RS-27). A series with mating
     * nucs keeps no laying number (RS-16).
     */
    suspend fun update(id: UUID, request: RearingSeriesRequest): WriteResult<RearingUpdate>

    /** RS-08: cancels the series on [date], which is not in the future, and deletes its open tasks. */
    suspend fun cancel(id: UUID, date: LocalDate): WriteResult<RearingSeries>

    /** RS-08: deletes the series with its open tasks and mating nucs; done tasks and queens stay. */
    suspend fun delete(id: UUID): WriteResult<Unit>

    /** RS-14: adds mating nucs to a series, all or none. The typed laying number of the series goes (RS-16). */
    suspend fun addCells(seriesId: UUID, input: RearingNucsInput): WriteResult<List<RearingCell>>

    /** RS-14: changes a mating nuc; it stays in its series and keeps its queen. */
    suspend fun updateCell(id: UUID, input: RearingNucInput): WriteResult<RearingCell>

    /** RS-14: removes a mating nuc from its series. */
    suspend fun deleteCell(id: UUID): WriteResult<Unit>
}
