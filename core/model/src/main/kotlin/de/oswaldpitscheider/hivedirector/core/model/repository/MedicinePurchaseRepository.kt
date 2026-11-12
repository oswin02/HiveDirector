package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The medicine purchases of the treatment register (TR-01). Reads return live records only. */
interface MedicinePurchaseRepository {
    /** Newest purchase date first (TR-03). */
    fun observeAll(): Flow<List<MedicinePurchase>>

    fun observe(id: UUID): Flow<MedicinePurchase?>

    suspend fun create(input: MedicinePurchaseInput): WriteResult<MedicinePurchase>

    suspend fun update(id: UUID, input: MedicinePurchaseInput): WriteResult<MedicinePurchase>

    /** TR-07: the receipts go with the purchase; treatments that name it are kept and show no purchase. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
