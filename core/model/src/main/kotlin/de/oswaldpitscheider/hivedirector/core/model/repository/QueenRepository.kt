package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** Queens and their assignments to colonies (QN-01 to QN-16, ADR 0072). Reads return live records only. "Today" is the device's local date. */
interface QueenRepository {
    /** Live queens, active first, then by year, newest first. */
    fun observeAll(): Flow<List<Queen>>

    fun observe(id: UUID): Flow<Queen?>

    /** All live assignments of all colonies, closed ones included (QN-11, QN-14). */
    fun observeAssignments(): Flow<List<QueenAssignment>>

    /** QN-01, QN-04, QN-05: creates the queen; with [assignTo] she heads that colony from its date in the same transaction (QN-10). */
    suspend fun create(input: QueenInput, assignTo: QueenPlacing? = null): WriteResult<Queen>

    suspend fun update(id: UUID, input: QueenInput): WriteResult<Queen>

    /** Deletes the queen with her assignments, all with the same `deletedAt`. Her daughters keep the soft reference. */
    suspend fun delete(id: UUID): WriteResult<Unit>

    /**
     * QN-10, QN-12, QN-13: the queen heads the colony from [QueenPlacing.from]; the open assignments of the colony and
     * of the queen close that day, and the colony's previous queen gets [QueenPlacing.previousStatus] if given.
     */
    suspend fun assign(queenId: UUID, placing: QueenPlacing): WriteResult<QueenAssignment>

    /** QN-13: the colony's current queen stops heading it on [on]; with [status] her status changes that day. */
    suspend fun end(colonyId: UUID, on: LocalDate, status: QueenStatus?): WriteResult<Unit>
}

/** A queen heading [colonyId] from [from]; [previousStatus] is what became of the queen there before (QN-13), null to keep it. */
data class QueenPlacing(val colonyId: UUID, val from: LocalDate, val previousStatus: QueenStatus? = null)
