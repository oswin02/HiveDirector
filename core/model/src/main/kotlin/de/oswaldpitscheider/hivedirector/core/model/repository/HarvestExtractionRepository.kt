package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The extractions of the batches (HV-22, ADR 0057). Reads return live (not deleted) records only. */
interface HarvestExtractionRepository {
    /** All extractions, newest first. */
    fun observeAll(): Flow<List<HarvestExtraction>>

    fun observeOfBatch(batchId: UUID): Flow<List<HarvestExtraction>>

    /**
     * Saves the extraction in the batch and gives it the open removals [removalIds], all or none: a removal that is not
     * there or belongs to another extraction rejects the whole extraction.
     */
    suspend fun record(input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction>

    /** Changes the extraction; its removals become exactly [removalIds], the ones left out are open again. */
    suspend fun update(id: UUID, input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction>

    /** Deletes the extraction; its removals are open again (HV-24). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
