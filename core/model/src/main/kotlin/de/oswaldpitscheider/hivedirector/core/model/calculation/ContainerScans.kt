package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import java.util.UUID

/** What a scanned container code leads to (QR-45, QR-47). */
sealed interface ContainerScan {
    /** The container holds this batch now. */
    data class Holds(val batchId: UUID) : ContainerScan

    /** The container is free: a batch can be started in it (HV-26). */
    data class Free(val container: HarvestContainer) : ContainerScan

    /** The code names no container: the container is created with this name and UUID (QR-47). */
    data class Unknown(val name: String, val containerId: UUID) : ContainerScan

    /** A container deleted before: a notice, nothing is created (QR-47). */
    data object Deleted : ContainerScan

    /** A hive code, another kind of text or no code at all. */
    data object NotContainer : ContainerScan
}

/** Decides what the scan of a container code means, from the containers and batches as they are (QR-45, QR-47). */
object ContainerScans {
    fun resolve(text: String, containers: List<HarvestContainer>, batches: List<HarvestBatch>, deletedIds: Set<UUID>): ContainerScan {
        val code = QrCode.parse(text) as? QrCode.ContainerCode ?: return ContainerScan.NotContainer
        val container = containers.firstOrNull { it.meta.id == code.containerId && !it.meta.isDeleted }
            ?: return if (code.containerId in deletedIds) ContainerScan.Deleted else ContainerScan.Unknown(code.name, code.containerId)
        val batch = HarvestContainers.holding(container.meta.id, batches)
        return if (batch != null) ContainerScan.Holds(batch.meta.id) else ContainerScan.Free(container)
    }
}
