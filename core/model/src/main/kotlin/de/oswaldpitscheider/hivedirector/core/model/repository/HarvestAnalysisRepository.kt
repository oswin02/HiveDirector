package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestAnalysisInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The lab analyses of the batches (HQ-03, ADR 0074). Reads return live (not deleted) records only. */
interface HarvestAnalysisRepository {
    /** All analyses, newest first. */
    fun observeAll(): Flow<List<HarvestAnalysis>>

    fun observeOfBatch(batchId: UUID): Flow<List<HarvestAnalysis>>

    suspend fun create(input: HarvestAnalysisInput): WriteResult<HarvestAnalysis>

    suspend fun update(id: UUID, input: HarvestAnalysisInput): WriteResult<HarvestAnalysis>

    /** Deletes the analysis with its lab reports, all with the same `deletedAt` (HQ-06). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
