package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// HV-28: the container types.
class ContainerTypesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val containers = FakeHarvestContainerRepository()
    private val types = FakeContainerTypeRepository(containers)
    private val settings = FakeSettingsRepository()
    private val vm by lazy { ContainerTypesViewModel(types, settings) }

    @Test
    fun `HV-28 a type is added with the prefix from its name and a size, and listed with the number of its containers`() {
        vm.startAdd()
        vm.edit("Eimer 25 kg")
        vm.editLabelSize(width = "50", height = "50")
        vm.save()

        val saved = types.types.value.single()
        assertEquals(listOf("EI-", LabelSize(50, 50)), listOf(saved.prefix, saved.labelSize))
        containers.containers.value = listOf(HarvestContainer(testMeta(), "Eimer 1", typeId = saved.meta.id))
        assertEquals(listOf(ContainerTypeRow(saved.meta.id, "Eimer 25 kg", "EI-", LabelSize(50, 50), 1)), vm.state.value.rows)
    }

    @Test
    fun `HV-28 a taken name, a bad prefix and a size that does not fit are each shown at their field`() {
        types.types.value = listOf(ContainerType(testMeta(), "Fass", "FA-"))
        settings.labelPage.value = LabelPage(60, 65, marginMm = 10, gapMm = 0)

        vm.startAdd()
        vm.edit("fass")
        vm.editPrefix("A|B")
        vm.editLabelSize(width = "200", height = "50")
        vm.save()

        val form = vm.state.value.form!!
        assertEquals(listOf(ValidationError.PREFIX_INVALID, ValidationError.LABELS_DO_NOT_FIT), listOf(form.prefixError, form.sizeError))
        vm.editPrefix("F-")
        vm.editLabelSize(width = "", height = "")
        vm.save()
        assertEquals(ValidationError.CONTAINER_TYPE_NAME_TAKEN, vm.state.value.form?.error)
    }

    @Test
    fun `HV-28 a type a container has is not deleted and the app says how many have it, an unused one is deleted after asking`() {
        val eimer = ContainerType(testMeta(), "Eimer", "EI-")
        val fass = ContainerType(testMeta(), "Fass", "FA-")
        types.types.value = listOf(eimer, fass)
        containers.containers.value = listOf(HarvestContainer(testMeta(), "Eimer 1", typeId = eimer.meta.id), HarvestContainer(testMeta(), "Eimer 2", typeId = eimer.meta.id))

        vm.startEdit(eimer.meta.id)
        vm.requestDelete()
        assertEquals(2, vm.state.value.form?.inUseBy)

        vm.startEdit(fass.meta.id)
        vm.requestDelete()
        assertEquals(true, vm.state.value.form?.confirmingDelete)
        vm.delete()
        assertNull(vm.state.value.form)
        assertEquals(listOf("Eimer"), types.types.value.map { it.name })
    }
}
