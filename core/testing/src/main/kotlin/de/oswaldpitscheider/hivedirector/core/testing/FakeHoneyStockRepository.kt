package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * The honey stock for tests: [stocks] are set by the test (the calculation has its own tests), the corrections are kept.
 * [stocksExceptSale] is what a sale edit sees when it asks without the lines of its own sale.
 */
class FakeHoneyStockRepository : HoneyStockRepository {
    val stocks = MutableStateFlow<List<BatchStock>>(emptyList())
    var stocksExceptSale: List<BatchStock>? = null
    val corrections = MutableStateFlow<List<HoneyCorrection>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(exceptSale: UUID?): Flow<List<BatchStock>> =
        if (exceptSale != null && stocksExceptSale != null) stocks.map { stocksExceptSale!! } else stocks

    override fun observeBatch(batchId: UUID): Flow<BatchStock?> = stocks.map { list -> list.find { it.batch.meta.id == batchId } }

    override fun observeCorrections(batchId: UUID): Flow<List<HoneyCorrection>> =
        corrections.map { list -> list.filter { it.batchId == batchId }.sortedByDescending { it.date } }

    override fun observeCorrection(id: UUID): Flow<HoneyCorrection?> = corrections.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: HoneyCorrectionInput): WriteResult<HoneyCorrection> = when (val result = input.toEntity(testMeta(), TODAY)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            corrections.value = corrections.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: HoneyCorrectionInput): WriteResult<HoneyCorrection> {
        val existing = corrections.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(batchId = existing.batchId).toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                corrections.value = corrections.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (corrections.value.none { it.meta.id == id }) return WriteResult.NotFound
        corrections.value = corrections.value.filterNot { it.meta.id == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }
}
