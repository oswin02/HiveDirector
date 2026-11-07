package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.validation.ContainerTypeInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The container types of the operation (HV-28, ADR 0062). Reads return live records only. */
interface ContainerTypeRepository {
    /** Live container types in natural order of their names (LO-07). */
    fun observeAll(): Flow<List<ContainerType>>

    /** HV-28: how many live containers have each type; types no container has are missing. */
    fun observeUsage(): Flow<Map<UUID, Int>>

    /** Rejects a name another live container type has, ignoring case (HV-28). */
    suspend fun create(input: ContainerTypeInput): WriteResult<ContainerType>

    suspend fun update(id: UUID, input: ContainerTypeInput): WriteResult<ContainerType>

    /** Rejects a type a live container has (HV-28). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
