package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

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

    private val removals = FakeHarvestRemovalRepository()
    private val extractions = FakeHarvestExtractionRepository(removals, harvest)
    private val persons = FakePersonRepository()

    private val containers = FakeHarvestContainerRepository()
    private val today = java.time.LocalDate.of(2026, 9, 20)

    private val analyses = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestAnalysisRepository(harvest)
    private val attachments = de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository()

    private val fillings = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestFillingRepository(harvest)
    private val liquefactions = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestLiquefactionRepository(harvest)

    private val cleanings = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestCleaningRepository()

    private fun detail() = BatchDetailViewModel(sept.meta.id, harvest, extractions, removals, analyses, attachments, fillings, liquefactions, cleanings, persons, containers, colonies, hives, apiaries, de.oswaldpitscheider.hivedirector.core.model.Clock { today.atTime(10, 0).toInstant(java.time.ZoneOffset.UTC) }, de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE)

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

    @Test
    fun `HV-22 HV-25 the extractions are listed newest first with date, person and amount, and count in the total`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        harvest.entries.value = listOf(entry(sept, 2_000))
        extractions.extractions.value = listOf(
            HarvestExtraction(testMeta(), sept.meta.id, LocalDate.of(2026, 9, 5), anna.meta.id, Grams(20_000)),
            HarvestExtraction(testMeta(), sept.meta.id, LocalDate.of(2026, 9, 6), null, Grams(10_500)),
            HarvestExtraction(testMeta(), UUID.randomUUID(), LocalDate.of(2026, 9, 7), null, Grams(99_000)),
        )

        val content = detail().content

        assertEquals(listOf(LocalDate.of(2026, 9, 6), LocalDate.of(2026, 9, 5)), content.extractions.map { it.date })
        assertEquals(listOf(null, "Anna"), content.extractions.map { it.personName })
        assertEquals(listOf(Grams(10_500), Grams(20_000)), content.extractions.map { it.amount })
        assertEquals(Grams(32_500), content.total)
    }

    @Test
    fun `HV-22 the estimated sum of the removals in the extractions is shown next to the total`() {
        val extraction = HarvestExtraction(testMeta(), sept.meta.id, LocalDate.of(2026, 9, 5), null, Grams(20_000))
        extractions.extractions.value = listOf(extraction)
        removals.removals.value = listOf(
            HarvestRemoval(testMeta(), linde.meta.id, LocalDate.of(2026, 9, 4), 5, Grams(10_000), extractionId = extraction.meta.id),
            HarvestRemoval(testMeta(), akazie.meta.id, LocalDate.of(2026, 9, 4), 4, Grams(9_000), extractionId = extraction.meta.id),
            HarvestRemoval(testMeta(), akazie.meta.id, LocalDate.of(2026, 9, 4), 4, Grams(7_000)),
        )

        val content = detail().content

        assertEquals(Grams(19_000), content.estimate)
        assertEquals(listOf(2), content.extractions.map { it.removals })
    }

    @Test
    fun `HV-26 the batch shows its container, a deleted one as deleted`() {
        val bucket = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(bucket)
        harvest.batches.value = listOf(sept.copy(containerId = bucket.meta.id))
        assertEquals(ContainerLabel.Named("Eimer 1"), detail().content.container)

        containers.containers.value = emptyList()
        assertEquals(ContainerLabel.Deleted, detail().content.container)

        harvest.batches.value = listOf(sept)
        assertNull(detail().content.container)
    }

    @Test
    fun `HV-27 container emptied frees the container today, once, and the batch keeps it`() {
        val bucket = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(bucket)
        harvest.batches.value = listOf(sept.copy(containerId = bucket.meta.id))
        val vm = detail()
        assertEquals(true, vm.content.canEmpty)

        vm.emptyContainer()

        val saved = harvest.batches.value.single()
        assertEquals(listOf(bucket.meta.id, today), listOf(saved.containerId, saved.emptiedOn))
        assertEquals(false, vm.content.canEmpty)
        assertEquals(today, vm.content.emptiedOn)
    }

    @Test
    fun `HQ-01 container emptied keeps the quality class and the mark of the batch`() {
        val bucket = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(bucket)
        harvest.batches.value = listOf(sept.copy(containerId = bucket.meta.id, qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.HEATHER, qualityMark = true))

        detail().emptyContainer()

        val saved = harvest.batches.value.single()
        assertEquals(listOf(de.oswaldpitscheider.hivedirector.core.model.QualityClass.HEATHER, true), listOf(saved.qualityClass, saved.qualityMark))
    }

    @Test
    fun `HV-32 the batch shows the tasks of its container as long as it is in it`() {
        val bucket = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(bucket)
        harvest.batches.value = listOf(sept.copy(containerId = bucket.meta.id))
        val vm = detail()
        assertEquals(bucket.meta.id, vm.content.tasksOf)

        vm.emptyContainer()

        assertNull(vm.content.tasksOf)
    }

    private fun analysis(date: String, water: Int? = null, hmf: Int? = null, batch: de.oswaldpitscheider.hivedirector.core.model.HarvestBatch = sept) =
        de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis(testMeta(), batch.meta.id, LocalDate.parse(date), "Labor", waterMilli = water, hmfMilli = hmf)

    @Test
    fun `HQ-03 the batch lists its analyses newest first with the number of lab reports`() {
        val old = analysis("2026-09-10", water = 17_000)
        val new = analysis("2026-09-18", water = 17_500)
        analyses.analyses.value = listOf(old, new)
        attachments.attachments.value = listOf(
            de.oswaldpitscheider.hivedirector.core.model.Attachment(
                testMeta(), null, null, de.oswaldpitscheider.hivedirector.core.model.AttachmentKind.LAB_REPORT, "e".repeat(64), "application/pdf", 10, null, 0, analysisId = new.meta.id,
            ),
        )

        val rows = detail().content.analyses

        assertEquals(listOf(new.meta.id, old.meta.id), rows.map { it.id })
        assertEquals(listOf(1, 0), rows.map { it.reports })
        assertEquals(listOf(LocalDate.parse("2026-09-18"), "Labor"), listOf(rows.first().date, rows.first().lab))
    }

    @Test
    fun `HQ-04 the batch shows how many values of its latest analysis are outside the limits`() {
        harvest.batches.value = listOf(sept.copy(qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.BLOSSOM, qualityMark = true))
        analyses.analyses.value = listOf(analysis("2026-09-10", water = 19_000, hmf = 30_000), analysis("2026-09-18", water = 17_500, hmf = 20_000))

        val vm = detail()
        assertEquals(1, vm.content.outsideLimits)

        harvest.batches.value = listOf(sept.copy(qualityMark = false))
        assertEquals(0, vm.content.outsideLimits)
    }

    @Test
    fun `HQ-04 a batch without an analysis shows no verdict`() {
        assertNull(detail().content.outsideLimits)
    }

    @Test
    fun `HQ-05 a batch with the mark and no analysis in its year shows the hint, later in the year`() {
        harvest.batches.value = listOf(sept.copy(qualityMark = true))
        val vm = detail()
        // Today is 20 September 2026 in this test: the hint waits until 1 October.
        assertEquals(false, vm.content.analysisMissing)
    }

    @Test
    fun `HQ-17 an extraction row shows its water content with its verdict, HQ-19 the batch the mean`() {
        harvest.batches.value = listOf(sept.copy(qualityClass = de.oswaldpitscheider.hivedirector.core.model.QualityClass.BLOSSOM, qualityMark = true))
        val a = HarvestExtraction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-06"), null, Grams(30_000), waterMilli = 17_000)
        val b = HarvestExtraction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-08"), null, Grams(10_000), waterMilli = 20_000)
        extractions.extractions.value = listOf(a, b)

        val content = detail().content

        assertEquals(
            listOf(20_000 to de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.TOO_HIGH, 17_000 to de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.WITHIN),
            content.extractions.map { it.waterMilli!! to it.waterVerdict!! },
        )
        assertEquals(17_750, content.meanWater)
        assertEquals(de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict.WITHIN, content.meanWaterVerdict)
    }

    @Test
    fun `HQ-07 the batch lists its fillings newest first with jars, label numbers and jar size`() {
        val a = de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(testMeta(), sept.meta.id, LocalDate.parse("2026-09-10"), 40, 1001, 1040, 500)
        val b = de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(testMeta(), sept.meta.id, LocalDate.parse("2026-09-15"), 12)
        fillings.fillings.value = listOf(a, b)

        val rows = detail().content.fillings

        assertEquals(listOf(b.meta.id, a.meta.id), rows.map { it.id })
        assertEquals(listOf(12, null, null, null), rows.first().let { listOf(it.jars, it.labelFrom, it.labelTo, it.jarGrams) })
        assertEquals(listOf(40, 1001, 1040, 500), rows.last().let { listOf(it.jars, it.labelFrom, it.labelTo, it.jarGrams) })
    }

    @Test
    fun `HQ-09 the batch lists its re-liquefyings and flags heat above 40 degrees, with the mark in the hint`() {
        val warm = de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-10"), 41, "Gerät A")
        val ok = de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-12"), 38)
        liquefactions.liquefactions.value = listOf(warm, ok)

        val vm = detail()

        assertEquals(listOf(ok.meta.id, warm.meta.id), vm.content.liquefactions.map { it.id })
        assertEquals(listOf(false, true), vm.content.liquefactions.map { it.aboveLimit })
        assertEquals(false, vm.content.heatedTooHigh)

        harvest.batches.value = listOf(sept.copy(qualityMark = true))
        assertEquals(true, vm.content.heatedTooHigh)
    }

    @Test
    fun `HQ-10 honey of the mark in its container for more than two years shows the storage hint`() {
        val bucket = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(bucket)
        harvest.batches.value = listOf(sept.copy(qualityMark = true, containerId = bucket.meta.id, date = LocalDate.parse("2024-09-01")))

        assertEquals(true, detail().content.storedTooLong)

        harvest.batches.value = listOf(sept.copy(qualityMark = true, containerId = bucket.meta.id, date = LocalDate.parse("2025-09-01")))
        assertEquals(false, detail().content.storedTooLong)
    }

    private fun cleaning(date: String, vararg items: de.oswaldpitscheider.hivedirector.core.model.CleaningItem) =
        de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning(testMeta(), LocalDate.parse(date), items.toSet(), emptySet(), "Spülmittel", null)

    @Test
    fun `HQ-15 an extraction and a filling show the cleanings of their day`() {
        val room = cleaning("2026-09-06", de.oswaldpitscheider.hivedirector.core.model.CleaningItem.ROOM)
        cleanings.cleanings.value = listOf(room, cleaning("2026-09-07", de.oswaldpitscheider.hivedirector.core.model.CleaningItem.ROOM))
        extractions.extractions.value = listOf(HarvestExtraction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-06"), null, Grams(10_000)))
        fillings.fillings.value = listOf(de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(testMeta(), sept.meta.id, LocalDate.parse("2026-09-08"), 10))

        val content = detail().content

        assertEquals(listOf(room.meta.id), content.extractions.single().cleanings.map { it.id })
        assertEquals(emptyList<java.util.UUID>(), content.fillings.single().cleanings.map { it.id })
    }

    @Test
    fun `HQ-16 a batch with the mark flags the days of work without a cleaning of the room or the equipment`() {
        harvest.batches.value = listOf(sept.copy(qualityMark = true))
        cleanings.cleanings.value = listOf(
            cleaning("2026-09-06", de.oswaldpitscheider.hivedirector.core.model.CleaningItem.JARS),
            cleaning("2026-09-08", de.oswaldpitscheider.hivedirector.core.model.CleaningItem.EQUIPMENT),
        )
        extractions.extractions.value = listOf(HarvestExtraction(testMeta(), sept.meta.id, LocalDate.parse("2026-09-06"), null, Grams(10_000)))
        fillings.fillings.value = listOf(de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(testMeta(), sept.meta.id, LocalDate.parse("2026-09-08"), 10))

        val vm = detail()

        assertEquals(true, vm.content.extractions.single().cleaningMissing)
        assertEquals(false, vm.content.fillings.single().cleaningMissing)

        harvest.batches.value = listOf(sept.copy(qualityMark = false))
        assertEquals(false, vm.content.extractions.single().cleaningMissing)
    }
}
