package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Honey removals from colonies (HV-12, ADR 0055). Reads return live (not deleted) records only. */
interface HarvestRemovalRepository {
    /** All removals, newest first, also those of deleted colonies (HV-24). */
    fun observeAll(): Flow<List<HarvestRemoval>>

    fun observeOfColony(colonyId: UUID): Flow<List<HarvestRemoval>>

    /** [combWeight]: the weight of a full honey comb of the colony's hive type, for the estimate (HV-17). */
    suspend fun create(input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval>

    /** Recalculates the estimate (HV-19); the extraction the removal belongs to stays. */
    suspend fun update(id: UUID, input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
