package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Combs and boxes given and taken at the colonies (CB-02). Reads return live records of live colonies only. */
interface CombChangeRepository {
    /** The colony's records, newest first (CB-06). */
    fun observeOfColony(colonyId: UUID): Flow<List<CombChange>>

    fun observe(id: UUID): Flow<CombChange?>

    /** Sets `hiveId` from the placements (CB-03); [followUp] is created in the same transaction (CB-04). */
    suspend fun create(input: CombChangeInput, followUp: TaskInput? = null): WriteResult<CombChange>

    /** Keeps the colony, determines `hiveId` again and increases the version (CB-05). */
    suspend fun update(id: UUID, input: CombChangeInput): WriteResult<CombChange>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
