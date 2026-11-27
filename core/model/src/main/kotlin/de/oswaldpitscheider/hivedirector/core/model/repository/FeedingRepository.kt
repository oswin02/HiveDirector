package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Feedings of the colonies (FD-04). Reads return live records of live colonies only. */
interface FeedingRepository {
    /** The colony's feedings, newest first (FD-09, FD-11). */
    fun observeOfColony(colonyId: UUID): Flow<List<Feeding>>

    fun observe(id: UUID): Flow<Feeding?>

    /** Sets `hiveId` from the placements (FD-05); [followUp] is created in the same transaction (FD-06). */
    suspend fun create(input: FeedingInput, followUp: TaskInput? = null): WriteResult<Feeding>

    /** Keeps the colony, determines `hiveId` again and increases the version (FD-07). */
    suspend fun update(id: UUID, input: FeedingInput): WriteResult<Feeding>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
