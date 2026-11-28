package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant

// HV-14: scanning hive after hive and entering the combs or kg of each removal.
class ScanRemovalViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val dadant1 = hive("V-1", type = HiveType.DADANT)
    private val dadant2 = hive("V-2", type = HiveType.DADANT)
    private val nuc = hive("N-1", type = HiveType.NUCLEUS_BOX)
    private val empty = hive("V-3")
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val mini = colony("Mini")
    private val hives = FakeHiveRepository().apply { hives.value = listOf(dadant1, dadant2, nuc, empty) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, akazie, mini)
        placements.value = listOf(placement(linde, dadant1, "2026-04-01"), placement(akazie, dadant2, "2026-04-01"), placement(mini, nuc, "2026-04-01"))
    }
    private val removals = FakeHarvestRemovalRepository()
    private val ownTypes = FakeOwnHiveTypeRepository(hives)
    private val typeSettings = FakeHiveTypeSettingRepository().apply {
        settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.DADANT, combWeight = Grams(2_000)))
    }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val harvest = FakeHarvestRepository()
    private val log = FakeErrorLog()

    /** The wall clock of the test; the camera sees the same label for as long as it is held in front of it. */
    private var now: Instant = Instant.parse("2026-10-31T10:00:00Z")
    private val clock = Clock { now }

    private fun scan() = ScanRemovalViewModel(
        removals, harvest, hives, colonies, ownTypes, typeSettings, persons, settings, clock, TEST_ZONE, log,
    )

    /** The label is taken away for a moment and held in front of the camera again. */
    private fun ScanRemovalViewModel.again(code: String) {
        now = now.plusSeconds(3)
        onCode(code)
    }

    private fun ScanRemovalViewModel.started(): ScanRemovalViewModel = also { it.start() }

    @Test
    fun `HV-14 the date, person and honey type are set once, today and this device's person first`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        settings.myPerson.value = anna.meta.id

        val setup = scan().state.value.setup

        assertEquals(listOf(TODAY, anna.meta.id, ""), listOf(setup.date, setup.personId, setup.honeyType))
    }

    @Test
    fun `HV-14 nothing is scanned before the start, and a date in the future does not start`() {
        val vm = scan()
        vm.onCode(QrCode.encode(dadant1))
        assertNull(vm.state.value.pending)

        vm.setSetup(vm.state.value.setup.copy(date = TODAY.plusDays(1)))
        vm.start()
        assertFalse(vm.state.value.scanning)
        assertEquals(ValidationError.DATE_IN_FUTURE, vm.state.value.setupError)

        vm.setSetup(vm.state.value.setup.copy(date = TODAY))
        vm.start()
        assertTrue(vm.state.value.scanning)
    }

    @Test
    fun `HV-14 a scanned hive asks for the combs, saving records the removal with the estimate and goes on scanning`() {
        val vm = scan()
        vm.setSetup(vm.state.value.setup.copy(honeyType = " Linden "))
        vm.start()

        vm.onCode(QrCode.encode(dadant1))
        assertEquals("Linde", vm.state.value.pending?.colony?.name)
        assertEquals(Grams(2_000), vm.state.value.pending?.combWeight)
        assertEquals(emptyList<Any>(), removals.removals.value)

        vm.setEntry(vm.state.value.entry.copy(combs = "6"))
        vm.save()

        val removal = removals.removals.value.single()
        assertEquals(listOf(linde.meta.id, TODAY, 6, Grams(12_000), "Linden"), listOf(removal.colonyId, removal.date, removal.combs, removal.amount, removal.honeyType))
        assertNull(vm.state.value.pending)
        assertEquals("Linde", vm.state.value.lastSaved?.name)
        assertEquals(1, vm.state.value.confirmations)
        assertTrue(vm.state.value.scanning)
    }

    @Test
    fun `HV-14 the weighed amount in kg is saved as it is`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))

        vm.setEntry(vm.state.value.entry.copy(amountKg = "11,5"))
        vm.save()

        assertEquals(Grams(11_500), removals.removals.value.single().amount)
    }

    @Test
    fun `HV-14 the weighed amount of a hive scanned again is shown as the language writes it`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(amountKg = "11,5"))
        vm.save()

        vm.again(QrCode.encode(dadant1))
        assertEquals("11,5", vm.state.value.entry.amountKg)
        vm.save()

        assertEquals(Grams(11_500), removals.removals.value.single().amount)
    }

    @Test
    fun `HV-14 a bad entry stays at the hive with its message and saves nothing, skipping drops the hive`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))

        vm.save()
        assertEquals(ValidationError.REMOVAL_AMOUNT_MISSING, vm.state.value.entryError)
        assertEquals(emptyList<Any>(), removals.removals.value)
        assertEquals("Linde", vm.state.value.pending?.colony?.name)

        vm.skip()
        assertNull(vm.state.value.pending)
        assertEquals(emptyList<Any>(), removals.removals.value)
    }

    @Test
    fun `HV-14 a hive without a colony, a type without removal, a deleted hive, an unknown label and a foreign code show a notice`() {
        val vm = scan().started()

        vm.onCode(QrCode.encode(empty))
        assertEquals(ScanNotice.HiveWithoutColony, vm.state.value.notice)
        vm.dismiss()

        vm.onCode(QrCode.encode(nuc))
        assertEquals(ScanNotice.RemovalNotAllowed("Mini"), vm.state.value.notice)
        vm.dismiss()

        val gone = hive("G-1")
        hives.deleted += gone.meta.id
        vm.onCode(QrCode.encode(gone))
        assertEquals(ScanNotice.DeletedHive, vm.state.value.notice)
        vm.dismiss()

        vm.onCode(QrCode.encode(hive("X-1")))
        assertEquals(ScanNotice.UnknownLabel, vm.state.value.notice)
        vm.dismiss()

        vm.onCode("https://example.org")
        assertEquals(ScanNotice.NotHiveDirectorCode, vm.state.value.notice)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun `HV-14 the camera seeing the label of a hive that is still held in front of it asks only once`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()

        now = now.plusMillis(500)
        vm.onCode(QrCode.encode(dadant1))
        now = now.plusMillis(500)
        vm.onCode(QrCode.encode(dadant1))

        assertNull(vm.state.value.pending)
        assertNull(vm.state.value.notice)
        assertEquals(1, removals.removals.value.size)
    }

    @Test
    fun `HV-14 a colony scanned again changes its removal, also after another colony was done in between`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()
        vm.again(QrCode.encode(dadant2))
        vm.setEntry(vm.state.value.entry.copy(combs = "4"))
        vm.save()

        vm.again(QrCode.encode(dadant1))

        assertEquals("Linde", vm.state.value.pending?.colony?.name)
        assertEquals("3", vm.state.value.entry.combs)
        vm.setEntry(vm.state.value.entry.copy(combs = "5"))
        vm.save()

        assertEquals(setOf(linde.meta.id to 5, akazie.meta.id to 4), removals.removals.value.map { it.colonyId to it.combs }.toSet())
        assertEquals(Grams(10_000), removals.removals.value.first { it.colonyId == linde.meta.id }.amount)
        assertEquals(2, removals.removals.value.size)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun `HV-14 the same label held again right after saving changes that removal`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()

        vm.again(QrCode.encode(dadant1))

        assertEquals("3", vm.state.value.entry.combs)
        assertEquals("Linde", vm.state.value.pending?.colony?.name)
    }

    @Test
    fun `HV-14 a hive skipped and held again after a pause asks again`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.skip()

        vm.again(QrCode.encode(dadant1))

        assertEquals("", vm.state.value.entry.combs)
        assertEquals("Linde", vm.state.value.pending?.colony?.name)
    }

    @Test
    fun `HV-14 a removal changed during the run is still deleted by undo all`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()
        vm.again(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "5"))
        vm.save()
        vm.finish()

        vm.undoAll()

        assertEquals(emptyList<Any>(), removals.removals.value)
        assertEquals(1, vm.state.value.summary?.undone?.removed)
    }

    @Test
    fun `HV-14 finishing shows the colonies with a removal and the notices`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()
        vm.onCode(QrCode.encode(empty))
        vm.dismiss()

        vm.finish()

        val summary = vm.state.value.summary
        assertEquals(listOf("Linde"), summary?.saved?.map { it.name })
        assertEquals(listOf(ScanNotice.HiveWithoutColony), summary?.notices)
        assertTrue(summary?.canUndo == true)
    }

    @Test
    fun `HV-14 undo all deletes the removals of the run and keeps a changed one, named`() {
        val vm = scan().started()
        vm.onCode(QrCode.encode(dadant1))
        vm.setEntry(vm.state.value.entry.copy(combs = "3"))
        vm.save()
        vm.onCode(QrCode.encode(dadant2))
        vm.setEntry(vm.state.value.entry.copy(combs = "4"))
        vm.save()
        val edited = removals.removals.value.first { it.colonyId == akazie.meta.id }
        removals.removals.value = removals.removals.value.map { if (it == edited) it.copy(meta = it.meta.copy(version = 2)) else it }
        vm.finish()

        vm.undoAll()

        assertEquals(listOf(akazie.meta.id), removals.removals.value.map { it.colonyId })
        assertEquals(1, vm.state.value.summary?.undone?.removed)
        assertEquals(listOf("Akazie"), vm.state.value.summary?.undone?.kept?.map { it.name })
        assertFalse(vm.state.value.summary?.canUndo == true)
    }
}
