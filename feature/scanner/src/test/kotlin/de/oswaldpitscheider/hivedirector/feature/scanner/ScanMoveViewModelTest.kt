package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// WA-20, ADR 0080: at an apiary, every scan moves a hive here or sets up a new one with its colony, at once.
class ScanMoveViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val target = apiary("Raps")
    private val orchard = apiary("Obstwiese")
    private val forest = apiary("Waldrand")
    private val here = hive("R-1", apiaryId = target.meta.id)
    private val v1 = hive("V-1", apiaryId = orchard.meta.id)
    private val w1 = hive("W-1", apiaryId = forest.meta.id)
    private val nowhere = hive("N-1")
    private val linde = colony("Linde")
    private val hives = FakeHiveRepository().apply { hives.value = listOf(here, v1, w1, nowhere) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde)
        placements.value = listOf(placement(linde, v1, "2026-05-01"))
    }
    private val scan = ScanMoveViewModel(
        target.meta.id, hives, FakeOwnHiveTypeRepository(hives), FakeHiveSetup(hives, colonies), TEST_CLOCK, TEST_ZONE, FakeErrorLog(),
    )

    private fun apiaryOf(id: UUID) = hives.hives.value!!.single { it.meta.id == id }.apiaryId

    @Test
    fun `WA-20 hives of other apiaries or without one move here at once, from today, and are confirmed`() {
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(w1))
        scan.onCode(QrCode.encode(nowhere))

        listOf(v1, w1, nowhere).forEach { assertEquals(target.meta.id, apiaryOf(it.meta.id)) }
        assertEquals(TODAY, hives.stays.value.single { it.hiveId == v1.meta.id && it.apiaryId == target.meta.id }.from)
        assertEquals(3, scan.state.value.moved)
        assertEquals(0, scan.state.value.created)
        assertEquals(3, scan.state.value.confirmations)
    }

    @Test
    fun `WA-20 a new label creates the hive with its type and a colony placed here from today`() {
        val id = UUID.randomUUID()

        scan.onCode(QrCode.encode(HiveNumber("R-2"), id, QrCode.TypeHint.Predefined(HiveType.NUCLEUS_BOX)))

        val created = hives.hives.value!!.single { it.meta.id == id }
        assertEquals("R-2", created.number.value)
        assertEquals(HiveType.NUCLEUS_BOX, created.type)
        assertEquals(target.meta.id, created.apiaryId)
        val placement = colonies.placements.value.single { it.hiveId == id }
        assertEquals(TODAY, placement.from)
        assertEquals(1, scan.state.value.created)
        assertEquals(1, scan.state.value.confirmations)
    }

    @Test
    fun `WA-20 a hive scanned again in the same run counts once and shows nothing`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(HiveNumber("R-2"), id))
        scan.onCode(QrCode.encode(HiveNumber("R-2"), id))

        assertEquals(1, scan.state.value.moved)
        assertEquals(1, scan.state.value.created)
        assertEquals(2, scan.state.value.confirmations)
        assertNull(scan.state.value.notice)
    }

    @Test
    fun `WA-20 a hive of this apiary, a deleted hive, a taken number, a container and another code show a notice, and scanning goes on`() {
        val gone = UUID.randomUUID()
        hives.deleted += gone

        scan.onCode(QrCode.encode(here))
        assertEquals(ScanNotice.AlreadyAtApiary, scan.state.value.notice)
        scan.dismiss()
        scan.onCode(QrCode.encode(HiveNumber("V-9"), gone))
        assertEquals(ScanNotice.DeletedHive, scan.state.value.notice)
        scan.dismiss()
        scan.onCode(QrCode.encode(HiveNumber("v-1"), UUID.randomUUID()))
        assertEquals(ScanNotice.NumberTaken("v-1", "V-1"), scan.state.value.notice)
        scan.dismiss()
        scan.onCode(QrCode.encodeContainer("Eimer 1", UUID.randomUUID()))
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)
        scan.dismiss()
        scan.onCode("https://example.org")
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)
        scan.dismiss()

        scan.onCode(QrCode.encode(v1))
        assertEquals(1, scan.state.value.moved)
        assertEquals(0, scan.state.value.created)
    }

    @Test
    fun `WA-20 done shows a summary of the hives moved and created`() {
        scan.onCode(QrCode.encode(w1))
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(HiveNumber("R-2"), UUID.randomUUID()))

        scan.done()

        assertEquals(ScanMoveSummary(moved = 2, created = 1), scan.state.value.summary)
    }
}
