package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The fillings of the batches (HQ-07, ADR 0074). Reads return live (not deleted) records only. */
interface HarvestFillingRepository {
    /** All, newest first. */
    fun observeAll(): Flow<List<HarvestFilling>>

    fun observeOfBatch(batchId: UUID): Flow<List<HarvestFilling>>

    suspend fun create(input: HarvestFillingInput): WriteResult<HarvestFilling>

    suspend fun update(id: UUID, input: HarvestFillingInput): WriteResult<HarvestFilling>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
