package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class BatchListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val removals = FakeHarvestRemovalRepository()
    private val extractions = FakeHarvestExtractionRepository(removals, harvest)
    private val analyses = FakeHarvestAnalysisRepository(harvest)
    private val liquefactions = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestLiquefactionRepository(harvest)

    @Test
    fun `HV-06 batches are listed newest first with the total of their entries`() {
        val july = batch("2026-07-A", "2026-07-10")
        val august = batch("2026-08-A", "2026-08-20")
        harvest.batches.value = listOf(july, august)
        harvest.entries.value = listOf(entry(july, 12_500, colony("Linde")), entry(july, 3_250), entry(august, 1_000))

        val rows = BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value.rows

        assertEquals(listOf("2026-08-A", "2026-07-A"), rows.map { it.code })
        assertEquals(listOf(Grams(1_000), Grams(15_750)), rows.map { it.total })
    }

    @Test
    fun `no batches shows the empty list`() {
        val state = BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value

        assertFalse(state.loading)
        assertTrue(state.rows.isEmpty())
    }

    @Test
    fun `HV-06 the total of a batch adds its extractions`() {
        val july = batch("2026-07-A", "2026-07-10")
        harvest.batches.value = listOf(july)
        harvest.entries.value = listOf(entry(july, 3_000))
        extractions.extractions.value = listOf(HarvestExtraction(testMeta(), july.meta.id, LocalDate.of(2026, 7, 11), null, Grams(20_000)))

        assertEquals(listOf(Grams(23_000)), BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value.rows.map { it.total })
    }

    @Test
    fun `HV-15 HV-21 the list says how many removals are not extracted yet`() {
        val july = batch("2026-07-A", "2026-07-10")
        harvest.batches.value = listOf(july)
        val taken = HarvestExtraction(testMeta(), july.meta.id, LocalDate.of(2026, 7, 11), null, Grams(20_000))
        extractions.extractions.value = listOf(taken)
        removals.removals.value = listOf(
            HarvestRemoval(testMeta(), UUID.randomUUID(), LocalDate.of(2026, 7, 9), 5, Grams(10_000)),
            HarvestRemoval(testMeta(), UUID.randomUUID(), LocalDate.of(2026, 7, 9), 5, Grams(10_000), extractionId = taken.meta.id),
        )

        assertEquals(1, BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value.notExtracted)
    }

    @Test
    fun `HQ-05 a batch with the mark and no analysis in its year is flagged in the list`() {
        val marked = batch("L26A01", "2026-07-10").copy(qualityMark = true)
        val analysed = batch("L26A02", "2026-07-11").copy(qualityMark = true)
        val plain = batch("L26A03", "2026-07-12")
        harvest.batches.value = listOf(marked, analysed, plain)
        analyses.analyses.value = listOf(
            de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis(testMeta(), analysed.meta.id, LocalDate.of(2026, 9, 1), waterMilli = 17_000),
        )

        val rows = BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value.rows.associate { it.code to it.analysisMissing }

        assertEquals(mapOf("L26A01" to true, "L26A02" to false, "L26A03" to false), rows)
    }

    @Test
    fun `HQ-09 HQ-10 a batch with the mark is flagged for heat above 40 degrees and for storage over two years`() {
        val hot = batch("L26A01", "2026-07-10").copy(qualityMark = true)
        val old = batch("L24A01", "2024-07-10").copy(qualityMark = true, containerId = UUID(0, 9))
        val plain = batch("L26A03", "2026-07-12")
        harvest.batches.value = listOf(hot, old, plain)
        liquefactions.liquefactions.value = listOf(
            de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction(testMeta(), hot.meta.id, LocalDate.of(2026, 8, 1), 45),
            de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction(testMeta(), plain.meta.id, LocalDate.of(2026, 8, 1), 45),
        )

        val rows = BatchListViewModel(harvest, extractions, removals, analyses, liquefactions, TEST_CLOCK, TEST_ZONE).state.value.rows.associateBy { it.code }

        assertEquals(listOf(true, false), listOf(rows.getValue("L26A01").heatedTooHigh, rows.getValue("L24A01").heatedTooHigh))
        assertEquals(false, rows.getValue("L26A03").heatedTooHigh)
        assertEquals(listOf(false, true, false), listOf("L26A01", "L24A01", "L26A03").map { rows.getValue(it).storedTooLong })
    }
}
