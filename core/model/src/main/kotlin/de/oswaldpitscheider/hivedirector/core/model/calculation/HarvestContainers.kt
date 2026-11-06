package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import java.util.UUID

/** What the containers hold (HV-26, HV-27), calculated from the batches; nothing is stored on the container. */
object HarvestContainers {
    /** The live batch in the container that was not emptied yet, or null when the container is free. */
    fun holding(containerId: UUID, batches: List<HarvestBatch>): HarvestBatch? =
        batches.firstOrNull { !it.meta.isDeleted && it.containerId == containerId && it.emptiedOn == null }

    /** The containers that hold no batch at the moment. */
    fun free(containers: List<HarvestContainer>, batches: List<HarvestBatch>): List<HarvestContainer> {
        val held = batches.filter { !it.meta.isDeleted && it.emptiedOn == null }.mapNotNullTo(HashSet()) { it.containerId }
        return containers.filter { !it.meta.isDeleted && it.meta.id !in held }
    }

    /** The containers the batch [batchId] may name: the free ones and the one it names already; null for a new batch. */
    fun offered(containers: List<HarvestContainer>, batches: List<HarvestBatch>, batchId: UUID?): List<HarvestContainer> {
        val own = batches.firstOrNull { it.meta.id == batchId }?.containerId
        val free = free(containers, batches.filter { it.meta.id != batchId }).mapTo(HashSet()) { it.meta.id }
        return containers.filter { it.meta.id == own || it.meta.id in free }
    }
}
