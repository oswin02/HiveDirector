package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class ContainerScansTest {

    private val day = LocalDate.of(2026, 7, 10)
    private val bucket = HarvestContainer(testMeta(), "Eimer 1")
    private val barrel = HarvestContainer(testMeta(), "Fass")
    private val held = HarvestBatch(testMeta(), "2026-07-A", day, containerId = bucket.meta.id)

    private fun scan(text: String, deleted: Set<UUID> = emptySet()) =
        ContainerScans.resolve(text, listOf(bucket, barrel), listOf(held), deleted)

    @Test
    fun `QR-45 a container that holds a batch opens that batch`() {
        assertEquals(ContainerScan.Holds(held.meta.id), scan(QrCode.encodeContainer("Eimer 1", bucket.meta.id)))
    }

    @Test
    fun `QR-45 a free container offers to start a batch in it, also one whose batch was emptied`() {
        assertEquals(ContainerScan.Free(barrel), scan(QrCode.encodeContainer("Fass", barrel.meta.id)))
        val emptied = held.copy(emptiedOn = day.plusDays(2))
        assertEquals(ContainerScan.Free(bucket), ContainerScans.resolve(QrCode.encodeContainer("Eimer 1", bucket.meta.id), listOf(bucket), listOf(emptied), emptySet()))
    }

    @Test
    fun `QR-47 a code of no container offers to create it with the name and UUID from the label`() {
        val id = UUID.randomUUID()

        assertEquals(ContainerScan.Unknown("Eimer 7", id), scan(QrCode.encodeContainer("Eimer 7", id)))
    }

    @Test
    fun `QR-47 a deleted container shows a notice and creates nothing`() {
        val id = UUID.randomUUID()

        assertEquals(ContainerScan.Deleted, scan(QrCode.encodeContainer("Eimer 7", id), deleted = setOf(id)))
    }

    @Test
    fun `QR-42 a hive code and any other text are no container scan`() {
        assertEquals(ContainerScan.NotContainer, scan(QrCode.encode(HiveNumber("V-1"), UUID.randomUUID())))
        assertEquals(ContainerScan.NotContainer, scan("https://example.org"))
    }
}
