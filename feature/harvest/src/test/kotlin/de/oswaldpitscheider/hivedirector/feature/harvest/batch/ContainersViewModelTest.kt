package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.task
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// HV-26: the containers of the honey harvest.
class ContainersViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val containers = FakeHarvestContainerRepository()
    private val harvest = FakeHarvestRepository()
    private val bucket = HarvestContainer(testMeta(), "Eimer 2")
    private val barrel = HarvestContainer(testMeta(), "Eimer 10")
    private val types = FakeContainerTypeRepository(containers)
    private val tasks = FakeTaskRepository()
    private val vm by lazy { ContainersViewModel(containers, harvest, types, tasks) }

    init {
        containers.containers.value = listOf(barrel, bucket)
    }

    @Test
    fun `HV-26 the containers are listed in natural order with the batch each holds, or free`() {
        harvest.batches.value = listOf(batch("2026-07-A", "2026-07-10").copy(containerId = bucket.meta.id))

        val rows = vm.state.value.rows

        assertEquals(listOf("Eimer 2", "Eimer 10"), rows.map { it.name })
        assertEquals(listOf("2026-07-A", null), rows.map { it.batchCode })
    }

    @Test
    fun `HV-27 a container whose batch was emptied is free`() {
        harvest.batches.value = listOf(batch("2026-07-A", "2026-07-10").copy(containerId = bucket.meta.id, emptiedOn = java.time.LocalDate.of(2026, 7, 12)))

        assertEquals(listOf(null, null), vm.state.value.rows.map { it.batchCode })
    }

    @Test
    fun `HV-26 a container is added and renamed, a taken or empty name is rejected with a message`() {
        vm.startAdd()
        vm.edit(" eimer 2 ")
        vm.save()
        assertEquals(ValidationError.CONTAINER_NAME_TAKEN, vm.state.value.form?.error)
        vm.edit("")
        vm.save()
        assertEquals(ValidationError.NAME_MISSING, vm.state.value.form?.error)
        vm.edit("Fass")
        vm.save()
        assertNull(vm.state.value.form)

        vm.startEdit(bucket.meta.id)
        assertEquals("Eimer 2", vm.state.value.form?.name)
        vm.edit("Eimer 3")
        vm.save()
        assertEquals(listOf("Eimer 3", "Eimer 10", "Fass"), vm.state.value.rows.map { it.name })
    }

    @Test
    fun `HV-26 a container is deleted after asking, its batch keeps the reference`() {
        val held = batch("2026-07-A", "2026-07-10").copy(containerId = bucket.meta.id)
        harvest.batches.value = listOf(held)
        vm.startEdit(bucket.meta.id)

        vm.requestDelete()
        assertEquals(true, vm.state.value.form?.confirmingDelete)
        vm.delete()

        assertNull(vm.state.value.form)
        assertEquals(listOf("Eimer 10"), vm.state.value.rows.map { it.name })
        assertEquals(bucket.meta.id, harvest.batches.value.single().containerId)
    }

    @Test
    fun `QR-43 long press selects containers for the labels, the selection can be cleared`() {
        vm.toggleSelection(bucket.meta.id)
        vm.toggleSelection(barrel.meta.id)
        vm.toggleSelection(bucket.meta.id)
        assertEquals(listOf(barrel.meta.id), vm.state.value.selected)

        vm.clearSelection()

        assertEquals(emptyList<Any>(), vm.state.value.selected)
    }

    @Test
    fun `HV-29 a container gets a type when it is added, the type is shown and can be changed back to none`() {
        val eimer = ContainerType(testMeta(), "Eimer", "EI-")
        types.types.value = listOf(eimer)

        vm.startAdd()
        vm.edit("Eimer 3")
        vm.pickType(eimer.meta.id)
        vm.save()

        val added = containers.containers.value.single { it.name == "Eimer 3" }
        assertEquals(eimer.meta.id, added.typeId)
        assertEquals("Eimer", vm.state.value.rows.single { it.name == "Eimer 3" }.typeName)
        vm.startEdit(added.meta.id)
        assertEquals(eimer.meta.id, vm.state.value.form?.typeId)
        vm.pickType(null)
        vm.save()
        assertNull(containers.containers.value.single { it.name == "Eimer 3" }.typeId)
    }

    @Test
    fun `HV-28 a container whose type was deleted elsewhere shows deleted type`() {
        containers.containers.value = listOf(bucket.copy(typeId = java.util.UUID.randomUUID()))

        assertEquals(true, vm.state.value.rows.single().typeDeleted)
    }

    @Test
    fun `HV-31 the list shows the number of open tasks of each container`() {
        tasks.tasks.value = listOf(
            task("Rühren", "2026-11-05").copy(containerId = bucket.meta.id),
            task("Abfüllen", "2026-11-09").copy(containerId = bucket.meta.id),
            task("Reinigen", "2026-11-01", doneAt = CHANGED_AT).copy(containerId = barrel.meta.id),
        )

        assertEquals(listOf(2, 0), vm.state.value.rows.map { it.openTasks })
    }
}
