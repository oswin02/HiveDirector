package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.testing.ownType
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.RoundSession
import de.oswaldpitscheider.hivedirector.core.model.calculation.Round
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveSetup
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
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

class ScanViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val colonies = FakeColonyRepository()
    private val apiaries = FakeApiaryRepository()
    private val blue = hive("V-1", name = "Große Blaue")
    private val empty = hive("V-2")
    private val linde = colony("Linde")
    private val home = apiary("Obstwiese")

    init {
        hives.hives.value = listOf(blue, empty)
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, blue, "2026-05-01"))
        apiaries.apiaries.value = listOf(home)
    }

    private val log = FakeErrorLog()
    private val session = RoundSession()
    private val types = FakeOwnHiveTypeRepository(hives)
    private val scan = ScanViewModel(hives, colonies, apiaries, types, FakeHiveSetup(hives, colonies), session, log)

    @Test
    fun `QR-22 and IN-08 a hive with a colony opens the colony for an inspection`() {
        scan.onCode(QrCode.encode(blue))

        assertEquals(ScanNavigation.Colony(linde.meta.id, printedNumber = null), scan.state.value.navigation)
    }

    @Test
    fun `IN-09 a hive without a colony opens the hive`() {
        scan.onCode(QrCode.encode(empty))

        assertEquals(ScanNavigation.Hive(empty.meta.id, printedNumber = null), scan.state.value.navigation)
    }

    @Test
    fun `QR-23 a differing number on the label is passed on`() {
        scan.onCode(QrCode.encode(HiveNumber("V-OLD"), blue.meta.id))

        assertEquals(ScanNavigation.Colony(linde.meta.id, printedNumber = "V-OLD"), scan.state.value.navigation)
    }

    @Test
    fun `QR-24 a foreign code and a deleted hive show a notice and scanning goes on afterwards`() {
        scan.onCode("https://example.org")
        assertEquals(ScanNotice.NotHiveDirectorCode, scan.state.value.notice)

        scan.onCode(QrCode.encode(blue))
        assertNull(scan.state.value.navigation)

        scan.dismiss()
        val gone = UUID.randomUUID()
        hives.deleted += gone
        scan.onCode(QrCode.encode(HiveNumber("V-9"), gone))
        assertEquals(ScanNotice.DeletedHive, scan.state.value.notice)
    }

    @Test
    fun `QR-25 an unknown label offers the new hive, which is created with the UUID from the code`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-007"), id))
        assertEquals(NewHiveForm(number = "V-007"), scan.state.value.newHive)
        assertEquals(listOf(null, home.meta.id), scan.state.value.apiaries.map { it.first })

        scan.updateNewHive(NewHiveForm(number = "V-007", name = "Ableger", apiaryId = home.meta.id, occupant = OccupantChoice.NOTHING))
        scan.createHive()

        val created = hives.hives.value!!.single { it.meta.id == id }
        assertEquals("V-007", created.number.value)
        assertEquals("Ableger", created.name)
        assertEquals(home.meta.id, created.apiaryId)
        assertEquals(ScanNavigation.Hive(id, printedNumber = null), scan.state.value.navigation)
    }

    @Test
    fun `QR-25 the offer asks for a new colony first and offers only active colonies without a hive`() {
        val swarm = colony("Schwarm")
        val dead = colony("Weg", status = ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, swarm, dead)

        scan.onCode(QrCode.encode(HiveNumber("V-007"), UUID.randomUUID()))

        assertEquals(OccupantChoice.NEW_COLONY, scan.state.value.newHive?.occupant)
        assertEquals(listOf(swarm.meta.id), scan.state.value.freeColonies.map { it.first })
    }

    @Test
    fun `QR-25 without a colony that has no hive, the existing colony is not offered`() {
        scan.onCode(QrCode.encode(HiveNumber("V-007"), UUID.randomUUID()))

        assertEquals(emptyList<Any>(), scan.state.value.freeColonies)
    }

    @Test
    fun `QR-27 a new colony is saved with the hive and placed from today, then the colony opens`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-007"), id))

        scan.createHive()

        val created = colonies.colonies.value.single { it != linde }
        val placement = colonies.placements.value.single { it.colonyId == created.meta.id }
        assertEquals(id, placement.hiveId)
        assertEquals(TODAY, placement.from)
        assertEquals(ScanNavigation.Colony(created.meta.id, printedNumber = null), scan.state.value.navigation)
    }

    @Test
    fun `QR-27 an existing colony is placed in the new hive and opens`() {
        val swarm = colony("Schwarm")
        colonies.colonies.value = listOf(linde, swarm)
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-007"), id))

        scan.updateNewHive(scan.state.value.newHive!!.copy(occupant = OccupantChoice.EXISTING, colonyId = swarm.meta.id))
        scan.createHive()

        assertEquals(id, colonies.placements.value.single { it.colonyId == swarm.meta.id }.hiveId)
        assertEquals(ScanNavigation.Colony(swarm.meta.id, printedNumber = null), scan.state.value.navigation)
    }

    @Test
    fun `QR-27 an existing colony must be picked before saving`() {
        scan.onCode(QrCode.encode(HiveNumber("V-007"), UUID.randomUUID()))

        scan.updateNewHive(scan.state.value.newHive!!.copy(occupant = OccupantChoice.EXISTING))

        assertEquals(false, scan.state.value.newHive?.canCreate)
    }

    @Test
    fun `QR-25 a label whose number is taken creates no hive and names the hive that has the number`() {
        scan.onCode(QrCode.encode(HiveNumber("v-2"), UUID.randomUUID()))

        assertEquals(ScanNotice.NumberTaken("v-2", "V-2"), scan.state.value.notice)
        assertEquals(2, hives.hives.value!!.size)
    }

    @Test
    fun `a navigation is handled once`() {
        scan.onCode(QrCode.encode(blue))

        scan.navigated()

        assertNull(scan.state.value.navigation)
    }

    @Test
    fun `ER-08 a scan leaves what it led to in the trail, without the code`() {
        scan.onCode(QrCode.encode(blue))
        scan.navigated()
        scan.onCode("https://example.org")

        assertEquals(listOf("QR code scanned: OpenColony", "QR code scanned: NotHiveDirectorCode"), log.steps.toList())
    }

    @Test
    fun `WA-06 during a round, scanning a hive of the apiary jumps to its colony`() {
        val akazie = colony("Akazie")
        session.start(Round(home.meta.id, listOf(akazie.meta.id, linde.meta.id), index = 0))

        scan.onCode(QrCode.encode(blue))

        assertEquals(ScanNavigation.BackToRound, scan.state.value.navigation)
        assertEquals(linde.meta.id, session.round.value?.current)
    }

    @Test
    fun `WA-06 during a round, a hive of another apiary shows a notice and the round goes on`() {
        session.start(Round(home.meta.id, listOf(UUID.randomUUID()), index = 0))
        val before = session.round.value

        scan.onCode(QrCode.encode(blue))

        assertEquals(ScanNotice.NotInRound, scan.state.value.notice)
        assertNull(scan.state.value.navigation)
        assertEquals(before, session.round.value)
    }

    @Test
    fun `QR-39 the offer preselects the type from the label, and the hive is created with it`() {
        val id = UUID.randomUUID()
        scan.onCode(QrCode.encode(HiveNumber("V-007"), id, QrCode.TypeHint.Predefined(HiveType.NUCLEUS_BOX)))

        assertEquals(HiveTypeChoice.Predefined(HiveType.NUCLEUS_BOX), scan.state.value.newHive?.type)
        assertEquals(HiveType.entries.size + 1, scan.state.value.typeChoices.size)
        scan.updateNewHive(scan.state.value.newHive!!.copy(occupant = OccupantChoice.NOTHING))
        scan.createHive()

        assertEquals(HiveType.NUCLEUS_BOX, hives.hives.value!!.single { it.meta.id == id }.type)
    }

    @Test
    fun `QR-39 an own type is preselected when this device knows it, otherwise no type`() {
        val warre = ownType("Warré")
        types.types.value = listOf(warre)

        scan.onCode(QrCode.encode(HiveNumber("V-008"), UUID.randomUUID(), QrCode.TypeHint.Own(warre.meta.id)))
        assertEquals(HiveTypeChoice.Own(warre.meta.id, "Warré"), scan.state.value.newHive?.type)
        scan.dismiss()

        scan.onCode(QrCode.encode(HiveNumber("V-009"), UUID.randomUUID(), QrCode.TypeHint.Own(UUID.randomUUID())))
        assertEquals(HiveTypeChoice.None, scan.state.value.newHive?.type)
        scan.dismiss()

        scan.onCode(QrCode.encode(HiveNumber("V-010"), UUID.randomUUID()))
        assertEquals(HiveTypeChoice.None, scan.state.value.newHive?.type)
    }
}
