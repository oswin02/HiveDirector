package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ScanPickViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val free = hive("V-1")
    private val taken = hive("V-2")
    private val retired = hive("V-3", status = HiveStatus.RETIRED)
    private val linde = colony("Linde")
    private val hives = FakeHiveRepository().apply { hives.value = listOf(free, taken, retired) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde)
        placements.value = listOf(placement(linde, taken, "2026-04-01"))
    }
    private val picked = PickedHive()
    private val log = FakeErrorLog()
    private val types = FakeOwnHiveTypeRepository(hives)
    private val scan = ScanPickViewModel(hives, colonies, FakeApiaryRepository().apply { apiaries.value = emptyList() }, types, picked, log)

    @Test
    fun `HM-40 a free hive is chosen and the scanner closes`() {
        scan.onCode(QrCode.encode(free))

        assertEquals(free.meta.id, picked.hive.value)
        assertTrue(scan.state.value.closed)
    }

    @Test
    fun `HM-40 an occupied or retired hive shows a notice and the picker stays open`() {
        scan.onCode(QrCode.encode(taken))
        assertEquals(ScanNotice.HiveOccupied, scan.state.value.notice)

        scan.dismiss()
        scan.onCode(QrCode.encode(retired))
        assertEquals(ScanNotice.HiveRetired, scan.state.value.notice)

        assertNull(picked.hive.value)
        assertFalse(scan.state.value.closed)
    }

    @Test
    fun `HM-40 a deleted hive and a foreign code show a notice`() {
        scan.onCode("https://example.org")
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)

        scan.dismiss()
        val gone = UUID.randomUUID()
        hives.deleted += gone
        scan.onCode(QrCode.encode(HiveNumber("V-9"), gone))
        assertEquals(ScanNotice.DeletedHive, scan.state.value.notice)
        assertNull(picked.hive.value)
    }

    @Test
    fun `HM-40 an unknown label offers the hive without the question about the colony and chooses it once saved`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-007"), id))
        assertEquals(NewHiveForm(number = "V-007", occupant = OccupantChoice.NOTHING), scan.state.value.newHive)

        scan.createHive()

        assertEquals("V-007", hives.hives.value!!.single { it.meta.id == id }.number.value)
        assertTrue(colonies.colonies.value == listOf(linde))
        assertEquals(id, picked.hive.value)
        assertTrue(scan.state.value.closed)
    }

    @Test
    fun `ER-08 a pick leaves what it led to in the trail, without the code`() {
        scan.onCode(QrCode.encode(free))

        assertEquals(listOf("QR code scanned: PickHive"), log.steps.toList())
    }

    @Test
    fun `QR-39 an unknown label offered while picking a hive preselects its type and creates the hive with it`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-020"), id, QrCode.TypeHint.Predefined(HiveType.MATING_NUC)))

        assertEquals(HiveTypeChoice.Predefined(HiveType.MATING_NUC), scan.state.value.newHive?.type)
        scan.createHive()

        assertEquals(HiveType.MATING_NUC, hives.hives.value!!.single { it.meta.id == id }.type)
    }
}
