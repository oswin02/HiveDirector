package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestLiquefactionInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The liquefactions of the batches (HQ-09, ADR 0074). Reads return live (not deleted) records only. */
interface HarvestLiquefactionRepository {
    /** All, newest first. */
    fun observeAll(): Flow<List<HarvestLiquefaction>>

    fun observeOfBatch(batchId: UUID): Flow<List<HarvestLiquefaction>>

    suspend fun create(input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction>

    suspend fun update(id: UUID, input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
