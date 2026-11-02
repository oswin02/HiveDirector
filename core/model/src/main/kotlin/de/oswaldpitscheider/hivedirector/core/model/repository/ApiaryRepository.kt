package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Apiaries on this device. Reads return live (not deleted) records only. */
interface ApiaryRepository {
    /** Live apiaries, sorted by name. */
    fun observeAll(): Flow<List<Apiary>>

    fun observe(id: UUID): Flow<Apiary?>

    suspend fun create(input: ApiaryInput): WriteResult<Apiary>

    suspend fun update(id: UUID, input: ApiaryInput): WriteResult<Apiary>

    /** Deletes the apiary and ends the open stays of its hives that day (HM-03, WA-11), in one transaction. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
