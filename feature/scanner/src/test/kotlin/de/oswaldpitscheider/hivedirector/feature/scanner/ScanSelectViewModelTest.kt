package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ScanSelectViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val orchard = apiary("Obstwiese")
    private val forest = apiary("Waldrand")
    private val v1 = hive("V-1", apiaryId = orchard.meta.id)
    private val v2 = hive("V-2", apiaryId = orchard.meta.id)
    private val empty = hive("V-3", apiaryId = orchard.meta.id)
    private val far = hive("W-1", apiaryId = forest.meta.id)
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val raps = colony("Raps")
    private val hives = FakeHiveRepository().apply { hives.value = listOf(v1, v2, empty, far) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, akazie, raps)
        placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"), placement(raps, far, "2026-04-01"))
    }
    private val selection = ColonySelection()
    private val scan = ScanSelectViewModel(orchard.meta.id, hives, colonies, selection, FakeErrorLog())

    @Test
    fun `WA-08 each scanned hive of the apiary adds its colony and is confirmed`() {
        scan.onCode(QrCode.encode(v2))
        scan.onCode(QrCode.encode(v1))

        assertEquals(listOf(akazie.meta.id, linde.meta.id), selection.at(orchard.meta.id))
        assertEquals(2, scan.state.value.confirmations)
        assertEquals(2, scan.state.value.selected)
    }

    @Test
    fun `WA-08 scanning a selected hive again changes nothing`() {
        scan.onCode(QrCode.encode(v1))
        scan.onCode(QrCode.encode(v1))

        assertEquals(1, scan.state.value.confirmations)
        assertNull(scan.state.value.notice)
    }

    @Test
    fun `WA-08 a hive without a colony or of another apiary shows a notice, and scanning goes on`() {
        scan.onCode(QrCode.encode(empty))
        assertEquals(ScanNotice.NotAtApiary, scan.state.value.notice)
        scan.dismiss()

        scan.onCode(QrCode.encode(far))
        assertEquals(ScanNotice.NotAtApiary, scan.state.value.notice)
        scan.dismiss()

        scan.onCode(QrCode.encode(v1))
        assertEquals(listOf(linde.meta.id), selection.at(orchard.meta.id))
    }

    @Test
    fun `WA-08 the same code in front of the camera after a notice does not show it again`() {
        scan.onCode(QrCode.encode(far))
        scan.dismiss()

        scan.onCode(QrCode.encode(far))

        assertNull(scan.state.value.notice)
    }
}
