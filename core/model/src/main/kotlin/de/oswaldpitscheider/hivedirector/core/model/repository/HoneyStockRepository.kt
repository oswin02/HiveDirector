package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** SA-08 to SA-10: the honey stock of the batches, calculated, and its corrections. Reads return live records only. */
interface HoneyStockRepository {
    /** The stock of every live batch, newest batch first; [exceptSale] leaves the lines of that sale out (SA-05). */
    fun observeAll(exceptSale: UUID? = null): Flow<List<BatchStock>>

    fun observeBatch(batchId: UUID): Flow<BatchStock?>

    /** The corrections of a batch, the newest first. */
    fun observeCorrections(batchId: UUID): Flow<List<HoneyCorrection>>

    fun observeCorrection(id: UUID): Flow<HoneyCorrection?>

    suspend fun create(input: HoneyCorrectionInput): WriteResult<HoneyCorrection>

    suspend fun update(id: UUID, input: HoneyCorrectionInput): WriteResult<HoneyCorrection>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
