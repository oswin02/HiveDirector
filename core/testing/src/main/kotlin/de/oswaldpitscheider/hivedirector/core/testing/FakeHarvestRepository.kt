package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory batches and entries with the validation of the inputs and the unique code (HV-02). Today is [TODAY]. */
class FakeHarvestRepository : HarvestRepository {
    val batches = MutableStateFlow<List<HarvestBatch>>(emptyList())
    val entries = MutableStateFlow<List<HarvestEntry>>(emptyList())

    override fun observeBatches(): Flow<List<HarvestBatch>> = batches.map { list -> list.sortedByDescending { it.date } }

    override fun observeBatch(id: UUID): Flow<HarvestBatch?> = batches.map { list -> list.find { it.meta.id == id } }

    override fun observeEntries(batchId: UUID): Flow<List<HarvestEntry>> = entries.map { list -> list.filter { it.batchId == batchId } }

    override fun observeAllEntries(): Flow<List<HarvestEntry>> = entries

    override fun observeEntriesOfColony(colonyId: UUID): Flow<List<HarvestEntry>> =
        entries.map { list -> list.filter { it.colonyId == colonyId } }

    override suspend fun createBatch(input: HarvestBatchInput): WriteResult<HarvestBatch> = saveBatch(input, testMeta())

    override suspend fun updateBatch(id: UUID, input: HarvestBatchInput): WriteResult<HarvestBatch> {
        val existing = batches.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return saveBatch(input, existing.meta.touch(CHANGED_AT, TEST_DEVICE))
    }

    /** HV-08: the entries go with the batch. */
    override suspend fun deleteBatch(id: UUID): WriteResult<Unit> {
        if (batches.value.none { it.meta.id == id }) return WriteResult.NotFound
        batches.value = batches.value.filterNot { it.meta.id == id }
        entries.value = entries.value.filterNot { it.batchId == id }
        return WriteResult.Saved(Unit)
    }

    override suspend fun createEntry(input: HarvestEntryInput): WriteResult<HarvestEntry> = saveEntry(input.toEntity(testMeta()))

    override suspend fun updateEntry(id: UUID, input: HarvestEntryInput): WriteResult<HarvestEntry> {
        val existing = entries.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return saveEntry(input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE)))
    }

    override suspend fun deleteEntry(id: UUID): WriteResult<Unit> {
        if (entries.value.none { it.meta.id == id }) return WriteResult.NotFound
        entries.value = entries.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun saveBatch(input: HarvestBatchInput, meta: RecordMeta): WriteResult<HarvestBatch> {
        val code = input.code?.trim()
        if (code != null && batches.value.any { it.meta.id != meta.id && it.code.equals(code, ignoreCase = true) }) {
            return WriteResult.Rejected(setOf(ValidationError.BATCH_CODE_TAKEN))
        }
        return when (val result = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                batches.value = batches.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }

    private fun saveEntry(result: Validated<HarvestEntry>): WriteResult<HarvestEntry> = when (result) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            entries.value = entries.value.filterNot { it.meta.id == result.value.meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}
