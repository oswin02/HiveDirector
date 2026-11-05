package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.Locale

class BatchDetailViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val sept = batch("2026-09-A", "2026-09-05")
    private val default = Locale.getDefault()

    @BeforeEach
    fun setUp() {
        Locale.setDefault(Locale.GERMAN)
        colonies.colonies.value = listOf(linde, akazie)
        harvest.batches.value = listOf(sept)
    }

    @AfterEach
    fun tearDown() = Locale.setDefault(default)

    private fun detail() = BatchDetailViewModel(sept.meta.id, harvest, colonies, hives, apiaries)

    private val BatchDetailViewModel.content get() = state.value.content!!

    @Test
    fun `WA-14 a colony's entry shows the apiary where its hive stood on the batch date`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v1 = hive("V-1")
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        hives.stays.value = listOf(stay(v1, orchard, from = "2026-07-10"))
        harvest.entries.value = listOf(entry(sept, 10_000, linde), entry(sept, 3_000, akazie))

        val sources = detail().content.entries.map { it.source }

        assertEquals(setOf(EntrySource.Colony("Linde", "Obstwiese"), EntrySource.Colony("Akazie", null)), sources.toSet())
    }

    @Test
    fun `HV-05 HV-06 and HV-09 entries per colony, for the whole extractor and of deleted colonies count towards the total`() {
        val gone = colony("Verkauft")
        harvest.entries.value = listOf(entry(sept, 12_500, linde), entry(sept, 3_000), entry(sept, 2_000, gone))

        val content = detail().content

        assertEquals("2026-09-A", content.batch.code)
        assertEquals(Grams(17_500), content.total)
        assertEquals(
            listOf(EntrySource.Colony("Linde"), EntrySource.WholeExtractor, EntrySource.DeletedColony),
            content.entries.map { it.source },
        )
    }

    @Test
    fun `HV-03 the colony is picked from the colonies, the whole extractor first`() {
        val vm = detail()
        vm.addEntry()

        assertEquals(listOf(null, akazie.meta.id, linde.meta.id), vm.state.value.dialog!!.colonies.map { it.first })
        assertNull(vm.state.value.dialog!!.form.colonyId)
    }

    @Test
    fun `HV-03 and HV-04 an entry is saved with its amount in grams`() {
        val vm = detail()
        vm.addEntry()
        vm.updateEntry(vm.state.value.dialog!!.form.copy(colonyId = linde.meta.id, amountKg = "12,5"))

        vm.saveEntry(next = false)

        val saved = harvest.entries.value.single()
        assertEquals(Grams(12_500), saved.amount)
        assertEquals(linde.meta.id, saved.colonyId)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `HV-04 an amount that is not greater than 0 is shown in the dialog`() {
        val vm = detail()
        vm.addEntry()
        vm.updateEntry(vm.state.value.dialog!!.form.copy(amountKg = "0"))

        vm.saveEntry(next = false)

        assertEquals(ValidationError.AMOUNT_NOT_POSITIVE, vm.state.value.dialog!!.error)
        assertTrue(harvest.entries.value.isEmpty())
    }

    @Test
    fun `save and next keeps the dialog open for the next colony`() {
        val vm = detail()
        vm.addEntry()
        vm.updateEntry(vm.state.value.dialog!!.form.copy(colonyId = akazie.meta.id, amountKg = "8"))

        vm.saveEntry(next = true)

        val dialog = vm.state.value.dialog!!
        assertEquals(linde.meta.id, dialog.form.colonyId)
        assertEquals("", dialog.form.amountKg)
        assertEquals(1, harvest.entries.value.size)
    }

    @Test
    fun `an entry is opened with its amount in kg, changed and deleted`() {
        val existing = entry(sept, 7_050, linde)
        harvest.entries.value = listOf(existing)
        val vm = detail()

        vm.openEntry(existing.meta.id)
        assertEquals("7,05", vm.state.value.dialog!!.form.amountKg)
        vm.updateEntry(vm.state.value.dialog!!.form.copy(amountKg = "7,5"))
        vm.saveEntry(next = false)
        assertEquals(Grams(7_500), harvest.entries.value.single().amount)

        vm.openEntry(existing.meta.id)
        vm.requestDeleteEntry()
        vm.deleteEntry()
        assertTrue(harvest.entries.value.isEmpty())
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `LF-13 deleting an entry asks first, and a cancelled deletion keeps it`() {
        val existing = entry(sept, 7_050, linde)
        harvest.entries.value = listOf(existing)
        val vm = detail()

        vm.openEntry(existing.meta.id)
        vm.requestDeleteEntry()

        assertTrue(vm.state.value.dialog!!.confirmingDelete)
        assertEquals(1, harvest.entries.value.size)

        vm.dismissDeleteEntry()

        assertTrue(!vm.state.value.dialog!!.confirmingDelete)
        assertEquals(1, harvest.entries.value.size)
    }

    @Test
    fun `a batch that no longer exists closes the screen`() {
        harvest.batches.value = emptyList()

        assertTrue(detail().state.value.closed)
    }
}
