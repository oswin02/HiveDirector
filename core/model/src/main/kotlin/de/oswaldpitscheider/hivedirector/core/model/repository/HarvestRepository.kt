package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Harvest batches and their entries. Reads return live (not deleted) records only. */
interface HarvestRepository {
    /** Live batches, newest extraction first. */
    fun observeBatches(): Flow<List<HarvestBatch>>

    fun observeBatch(id: UUID): Flow<HarvestBatch?>

    /** Entries of the batch, including entries of deleted colonies (HV-09). */
    fun observeEntries(batchId: UUID): Flow<List<HarvestEntry>>

    /** All live entries of all batches, e.g. for the batch totals in the list (HV-06). */
    fun observeAllEntries(): Flow<List<HarvestEntry>>

    /** Entries recorded for the colony, also after the colony was deleted. */
    fun observeEntriesOfColony(colonyId: UUID): Flow<List<HarvestEntry>>

    /** Rejects a code used by another live batch, ignoring case (HV-02). */
    suspend fun createBatch(input: HarvestBatchInput): WriteResult<HarvestBatch>

    suspend fun updateBatch(id: UUID, input: HarvestBatchInput): WriteResult<HarvestBatch>

    /** Deletes the batch with its entries, all with the same `deletedAt` (HV-08). */
    suspend fun deleteBatch(id: UUID): WriteResult<Unit>

    suspend fun createEntry(input: HarvestEntryInput): WriteResult<HarvestEntry>

    suspend fun updateEntry(id: UUID, input: HarvestEntryInput): WriteResult<HarvestEntry>

    suspend fun deleteEntry(id: UUID): WriteResult<Unit>
}
