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
    fun free(containers: List<HarvestContainer>, batches: List<HarvestBatch>): List<HarvestContainer> =
        containers.filter { !it.meta.isDeleted && holding(it.meta.id, batches) == null }
}
