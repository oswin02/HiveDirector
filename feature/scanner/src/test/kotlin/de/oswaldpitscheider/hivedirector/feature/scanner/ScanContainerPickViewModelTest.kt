package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.PickedContainer
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// QR-45, QR-47: picking a container for a batch by scanning its label.
class ScanContainerPickViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val containers = FakeHarvestContainerRepository()
    private val harvest = FakeHarvestRepository()
    private val picked = PickedContainer()
    private val log = FakeErrorLog()
    private val scan = ScanContainerPickViewModel(containers, harvest, picked, log)

    private val bucket = HarvestContainer(testMeta(), "Eimer 1")

    init {
        containers.containers.value = listOf(bucket)
    }

    @Test
    fun `QR-45 a free container is picked and the scanner closes`() {
        scan.onCode(QrCode.encodeContainer("Eimer 1", bucket.meta.id))

        assertEquals(bucket.meta.id, picked.container.value)
        assertEquals(true, scan.state.value.closed)
    }

    @Test
    fun `QR-45 a container that holds a batch is not picked, a notice says so`() {
        harvest.batches.value = listOf(batch("2026-07-A", "2026-07-10").copy(containerId = bucket.meta.id))

        scan.onCode(QrCode.encodeContainer("Eimer 1", bucket.meta.id))

        assertNull(picked.container.value)
        assertEquals(ScanNotice.ContainerInUse, scan.state.value.notice)
    }

    @Test
    fun `QR-47 a label of no container offers to create it and picks it`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encodeContainer("Eimer 7", id))
        assertEquals("Eimer 7", scan.state.value.newContainer?.name)

        scan.createContainer()

        assertEquals(id, picked.container.value)
        assertEquals(listOf("Eimer 7"), containers.containers.value.filter { it.meta.id == id }.map { it.name })
    }

    @Test
    fun `QR-42 a hive code and a deleted container only show a notice`() {
        scan.onCode(QrCode.encode(HiveNumber("V-1"), UUID.randomUUID()))
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)
        scan.dismiss()

        val gone = UUID.randomUUID()
        containers.deleted += gone
        scan.onCode(QrCode.encodeContainer("Eimer 9", gone))

        assertEquals(ScanNotice.DeletedContainer, scan.state.value.notice)
        assertNull(picked.container.value)
    }
}
