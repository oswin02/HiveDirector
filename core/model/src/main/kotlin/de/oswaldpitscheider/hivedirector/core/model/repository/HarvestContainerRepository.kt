package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The containers of honey (HV-26, ADR 0057). Reads return live (not deleted) records only. */
interface HarvestContainerRepository {
    /** Live containers in natural order of their names (LO-07). */
    fun observeAll(): Flow<List<HarvestContainer>>

    /** Rejects a name another live container has, ignoring case (HV-26). [id] is the UUID of a label printed in advance (QR-47). */
    suspend fun create(input: HarvestContainerInput, id: UUID? = null): WriteResult<HarvestContainer>

    suspend fun update(id: UUID, input: HarvestContainerInput): WriteResult<HarvestContainer>

    /** A batch keeps naming its container (HV-26). */
    suspend fun delete(id: UUID): WriteResult<Unit>

    /** QR-47: true when a container with this UUID existed and was deleted. */
    suspend fun isDeleted(id: UUID): Boolean
}
