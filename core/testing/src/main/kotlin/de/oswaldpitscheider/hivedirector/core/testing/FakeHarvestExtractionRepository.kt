package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** The extractions for tests: [extractions] are set by the test; the writes are not needed by the screens that read them. */
class FakeHarvestExtractionRepository : HarvestExtractionRepository {
    val extractions = MutableStateFlow<List<HarvestExtraction>>(emptyList())

    override fun observeAll(): Flow<List<HarvestExtraction>> = extractions.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestExtraction>> = extractions.map { list -> list.filter { it.batchId == batchId } }

    override suspend fun record(input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> = error("Not used by the tests")

    override suspend fun update(id: UUID, input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> = error("Not used by the tests")

    override suspend fun delete(id: UUID): WriteResult<Unit> = error("Not used by the tests")
}
