package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Treatments of colonies. Reads return live (not deleted) records only. */
interface TreatmentRepository {
    /** All live treatments, e.g. to schedule withdrawal notifications. */
    fun observeAll(): Flow<List<Treatment>>

    /** The colony's treatments, newest first. */
    fun observeOfColony(colonyId: UUID): Flow<List<Treatment>>

    fun observe(id: UUID): Flow<Treatment?>

    suspend fun create(input: TreatmentInput): WriteResult<Treatment>

    suspend fun update(id: UUID, input: TreatmentInput): WriteResult<Treatment>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
