package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory purchases with the validation of [MedicinePurchaseInput]. Today is [TODAY]. */
class FakeMedicinePurchaseRepository : MedicinePurchaseRepository {
    val purchases = MutableStateFlow<List<MedicinePurchase>>(emptyList())

    override fun observeAll(): Flow<List<MedicinePurchase>> = purchases.map { list -> list.sortedByDescending { it.purchasedOn } }

    override fun observe(id: UUID): Flow<MedicinePurchase?> = purchases.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: MedicinePurchaseInput): WriteResult<MedicinePurchase> =
        when (val result = input.toEntity(testMeta(), TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                purchases.value = purchases.value + result.value
                WriteResult.Saved(result.value)
            }
        }

    override suspend fun update(id: UUID, input: MedicinePurchaseInput): WriteResult<MedicinePurchase> {
        val existing = purchases.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                purchases.value = purchases.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (purchases.value.none { it.meta.id == id }) return WriteResult.NotFound
        purchases.value = purchases.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
