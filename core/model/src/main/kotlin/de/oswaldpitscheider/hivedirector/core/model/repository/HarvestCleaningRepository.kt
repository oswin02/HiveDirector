package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestCleaningInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The cleanings of the extraction room (HQ-13, ADR 0074). Reads return live (not deleted) records only. */
interface HarvestCleaningRepository {
    /** All, newest first. */
    fun observeAll(): Flow<List<HarvestCleaning>>

    suspend fun find(id: UUID): HarvestCleaning?

    suspend fun create(input: HarvestCleaningInput): WriteResult<HarvestCleaning>

    suspend fun update(id: UUID, input: HarvestCleaningInput): WriteResult<HarvestCleaning>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
