package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// QR-43, QR-44: labels of containers, for existing ones and in advance.
@OptIn(ExperimentalCoroutinesApi::class)
class ContainerLabelsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val containers = FakeHarvestContainerRepository()
    private val settings = FakeSettingsRepository()
    private var nextId = 100L
    private val ids = IdGenerator { UUID(0, nextId++) }
    private val written = mutableListOf<List<LabelContent>>()
    private val writer = LabelPdfWriter { _, labels, _ -> written += labels; 1 }
    private val log = FakeErrorLog()
    private val computation = StandardTestDispatcher(main.dispatcher.scheduler)

    private val bucket = HarvestContainer(testMeta(), "Eimer 1")
    private val barrel = HarvestContainer(testMeta(), "Fass")

    init {
        containers.containers.value = listOf(bucket, barrel)
    }

    private val types = FakeContainerTypeRepository(containers)

    private fun labelsOf(containerIds: List<UUID>?) = ContainerLabelsViewModel(containerIds, containers, types, settings, ids, writer, log, computation)

    @Test
    fun `QR-43 the labels of the selected containers carry the container code, the name and the colour of containers`() {
        val state = labelsOf(listOf(bucket.meta.id, barrel.meta.id)).state.value

        assertEquals(listOf("Eimer 1", "Fass"), state.labels.map { it.title })
        assertEquals(listOf(QrCode.ContainerCode("Eimer 1", bucket.meta.id), QrCode.ContainerCode("Fass", barrel.meta.id)), state.labels.map { QrCode.parse(it.code) })
        assertEquals(listOf(LabelColours.CONTAINER, LabelColours.CONTAINER), state.labels.map { it.colour })
        assertEquals(listOf(null, null), state.labels.map { it.type })
        assertEquals(listOf(null, null), state.labels.map { it.number })
    }

    @Test
    fun `QR-49 QR-50 with labels for the app only, containers get the short code`() {
        settings.labelCodes.value = LabelCodes.APP_ONLY

        val codes = labelsOf(listOf(bucket.meta.id)).state.value.labels.map { it.code }

        assertEquals(listOf(QrCode.encodeContainer("Eimer 1", bucket.meta.id, LabelCodes.APP_ONLY)), codes)
    }

    @Test
    fun `QR-43 the app line follows the label setting`() {
        settings.labelAppLine.value = false

        assertEquals(listOf(false), labelsOf(listOf(bucket.meta.id)).state.value.labels.map { it.appLine })
    }

    @Test
    fun `QR-44 labels in advance have new UUIDs and the names of the range, names of live containers are left out`() {
        containers.containers.value = containers.containers.value + HarvestContainer(testMeta(), "Eimer-002")
        val vm = labelsOf(null)

        vm.updateAdvance(AdvanceForm(prefix = "Eimer-", from = "1", to = "3"))

        val state = vm.state.value
        assertEquals(listOf("Eimer-001", "Eimer-003"), state.labels.map { it.title })
        assertEquals(listOf("Eimer-002"), state.skipped)
        val parsed = state.labels.map { QrCode.parse(it.code) as QrCode.ContainerCode }
        assertEquals(listOf("Eimer-001", "Eimer-003"), parsed.map { it.name })
        assertEquals(2, parsed.map { it.containerId }.toSet().size)
    }

    @Test
    fun `QR-44 an invalid range shows its message and no labels`() {
        val vm = labelsOf(null)

        vm.updateAdvance(AdvanceForm(prefix = "Eimer-", from = "5", to = "1"))

        assertTrue(vm.state.value.labels.isEmpty())
        assertEquals(ValidationError.LABEL_RANGE_INVALID, vm.state.value.error)
        vm.updateAdvance(AdvanceForm(prefix = "Eimer-", from = "x", to = "1"))
        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, vm.state.value.error)
    }

    @Test
    fun `QR-43 the preview is built and the PDF holds exactly the labels`() = runTest(main.dispatcher) {
        val vm = labelsOf(listOf(bucket.meta.id))
        advanceUntilIdle()

        assertEquals(1, vm.state.value.preview.size)
        vm.writePdf(java.io.ByteArrayOutputStream())

        assertEquals(listOf("Eimer 1"), written.single().map { it.title })
        assertNull(vm.state.value.advance)
    }

    @Test
    fun `HV-29 QR-52 a container's label takes the size of its type`() {
        val eimer = ContainerType(testMeta(), "Eimer", "EI-", LabelSize(45, 50))
        types.types.value = listOf(eimer)
        containers.containers.value = listOf(bucket.copy(typeId = eimer.meta.id), barrel)

        val state = labelsOf(listOf(bucket.meta.id, barrel.meta.id)).state.value

        assertEquals(listOf(LabelSize(45, 50), null), state.labels.map { it.size })
        assertEquals(2, state.pages)
    }

    @Test
    fun `QR-53 picking a container type for labels in advance presets its prefix and size, without a type Eimer-`() {
        val fass = ContainerType(testMeta(), "Fass", "FA-", LabelSize(90, 65))
        types.types.value = listOf(fass)
        val vm = labelsOf(null)
        assertEquals("Eimer-", vm.state.value.advance?.prefix)
        assertEquals(listOf(fass.meta.id to "Fass"), vm.state.value.containerTypeChoices)

        vm.updateAdvance(vm.state.value.advance!!.copy(containerTypeId = fass.meta.id))

        assertEquals("FA-", vm.state.value.advance?.prefix)
        assertEquals("FA-001", vm.state.value.labels.first().title)
        assertEquals(LabelSize(90, 65), vm.state.value.labels.first().size)
        vm.updateAdvance(vm.state.value.advance!!.copy(containerTypeId = null))
        assertEquals("Eimer-", vm.state.value.advance?.prefix)
    }
}
