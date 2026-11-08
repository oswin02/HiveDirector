package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.hive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// WA-20: scanning the hives of other apiaries to move them to this apiary.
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
    private val hives = FakeHiveRepository().apply { hives.value = listOf(here, v1, w1, nowhere) }
    private val scan = ScanMoveViewModel(target.meta.id, hives, FakeErrorLog())

    @Test
    fun `WA-20 hives of any other apiary are counted and confirmed, also hives without a colony or an apiary`() {
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(w1))
        scan.onCode(QrCode.encode(nowhere))

        assertEquals(3, scan.state.value.count)
        assertEquals(3, scan.state.value.confirmations)
    }

    @Test
    fun `WA-20 a hive scanned again is counted once`() {
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(v1))

        assertEquals(1, scan.state.value.count)
        assertNull(scan.state.value.notice)
    }

    @Test
    fun `WA-20 a hive of this apiary, a deleted hive, an unknown label and another code show a notice, and scanning goes on`() {
        val gone = UUID.randomUUID()
        hives.deleted += gone

        scan.onCode(QrCode.encode(here))
        assertEquals(ScanNotice.AlreadyAtApiary, scan.state.value.notice)
        scan.dismiss()
        scan.onCode(QrCode.encode(HiveNumber("V-9"), gone))
        assertEquals(ScanNotice.DeletedHive, scan.state.value.notice)
        scan.dismiss()
        scan.onCode(QrCode.encode(HiveNumber("V-8"), UUID.randomUUID()))
        assertEquals(ScanNotice.UnknownLabel, scan.state.value.notice)
        scan.dismiss()
        scan.onCode("https://example.org")
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)
        scan.dismiss()

        scan.onCode(QrCode.encode(v1))
        assertEquals(1, scan.state.value.count)
    }

    @Test
    fun `WA-20 done with hives opens the migration of these hives to this apiary, without hives it closes`() {
        assertEquals(ScanMoveDone.Close, scan.done())

        scan.onCode(QrCode.encode(w1))
        scan.onCode(QrCode.encode(v1))

        assertEquals(ScanMoveDone.Migrate(target.meta.id, listOf(w1.meta.id, v1.meta.id)), scan.done())
    }
}
