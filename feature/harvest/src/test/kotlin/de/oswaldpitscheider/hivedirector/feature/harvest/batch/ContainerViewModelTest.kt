package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.testing.FakeContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// HV-31: one container with its batch; its tasks come from another feature.
class ContainerViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val containers = FakeHarvestContainerRepository()
    private val harvest = FakeHarvestRepository()
    private val types = FakeContainerTypeRepository(containers)
    private val bucket = ContainerType(testMeta(), "Eimer", "EI-")
    private val eimer = HarvestContainer(testMeta(), "Eimer 1", typeId = bucket.meta.id)

    init {
        containers.containers.value = listOf(eimer)
        types.types.value = listOf(bucket)
    }

    private fun containerOf() = ContainerViewModel(eimer.meta.id, containers, harvest, types)

    @Test
    fun `HV-31 the container shows its name, type and the batch it holds`() {
        val held = batch("2026-07-A", "2026-07-10").copy(containerId = eimer.meta.id)
        harvest.batches.value = listOf(held)

        val state = containerOf().state.value

        assertEquals(listOf("Eimer 1", "Eimer"), listOf(state.name, state.typeName))
        assertEquals(held.meta.id to "2026-07-A", state.batch)
    }

    @Test
    fun `HV-31 a container without a batch is free`() {
        harvest.batches.value = listOf(batch("2026-07-A", "2026-07-10").copy(containerId = eimer.meta.id, emptiedOn = java.time.LocalDate.of(2026, 7, 12)))

        val state = containerOf().state.value

        assertNull(state.batch)
        assertFalse(state.closed)
    }

    @Test
    fun `HV-31 the screen closes when the container is deleted`() = runTest {
        val vm = containerOf()

        containers.delete(eimer.meta.id)

        assertTrue(vm.state.value.closed)
    }
}
