package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class HarvestContainersTest {

    private val day = LocalDate.of(2026, 7, 10)
    private val bucket1 = HarvestContainer(testMeta(), "Eimer 1")
    private val bucket2 = HarvestContainer(testMeta(), "Eimer 2")
    private val bucket3 = HarvestContainer(testMeta(), "Eimer 3")

    private fun batch(code: String, container: HarvestContainer?, emptied: LocalDate? = null) =
        HarvestBatch(testMeta(), code, day, containerId = container?.meta?.id, emptiedOn = emptied)

    @Test
    fun `HV-26 a container holds the batch that names it until that batch is emptied, else it is free`() {
        val full = batch("A", bucket1)
        val emptied = batch("B", bucket2, emptied = day.plusDays(3))
        val all = listOf(bucket1, bucket2, bucket3)

        assertEquals(listOf(bucket2, bucket3), HarvestContainers.free(all, listOf(full, emptied)))
        assertEquals(full, HarvestContainers.holding(bucket1.meta.id, listOf(full, emptied)))
        assertEquals(null, HarvestContainers.holding(bucket2.meta.id, listOf(full, emptied)))
    }

    @Test
    fun `HV-27 a deleted batch no longer holds its container`() {
        val gone = batch("A", bucket1).let { it.copy(meta = it.meta.copy(deletedAt = it.meta.updatedAt)) }

        assertEquals(listOf(bucket1), HarvestContainers.free(listOf(bucket1), listOf(gone)))
    }

    @Test
    fun `HV-26 a new batch is offered the free containers, a batch being edited also its own`() {
        val full = batch("A", bucket1)
        val other = batch("B", bucket2)
        val all = listOf(bucket1, bucket2, bucket3)

        assertEquals(listOf(bucket3), HarvestContainers.offered(all, listOf(full, other), batchId = null))
        assertEquals(listOf(bucket1, bucket3), HarvestContainers.offered(all, listOf(full, other), batchId = full.meta.id))
    }
}
