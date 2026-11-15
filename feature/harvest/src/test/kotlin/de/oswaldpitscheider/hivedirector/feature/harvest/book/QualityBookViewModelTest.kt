package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookReport
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// HQ-11: the year choice and the export of the operation book.
class QualityBookViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val removals = FakeHarvestRemovalRepository()
    private val cleanings = FakeHarvestCleaningRepository()
    private val inputs = QualityBookInputs(
        harvest, FakeHarvestExtractionRepository(removals, harvest), removals, FakeHarvestAnalysisRepository(harvest), FakeHarvestFillingRepository(harvest),
        FakeHarvestLiquefactionRepository(harvest), cleanings, FakeTreatmentRepository(), FakeColonyRepository(), FakeHiveRepository(), FakeApiaryRepository().apply { apiaries.value = emptyList() },
    )

    private var written: QualityBookReport? = null
    private var address: String? = "/cache/harvest/operation-book-2026.pdf"
    private val exporter = QualityBookExporter { report ->
        written = report
        address
    }

    // Today is 31 October 2026 in the test clock.
    private fun viewModel() = QualityBookViewModel(inputs, exporter, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HQ-11 the year choice offers the current year first, then the years with batches`() {
        harvest.batches.value = listOf(batch("L24A01", "2024-07-01"), batch("L25A01", "2025-07-01"))
        val vm = viewModel()

        vm.choose()

        assertTrue(vm.state.value.choosing)
        assertEquals(listOf(2026, 2025, 2024), vm.state.value.years)
        vm.dismiss()
        assertFalse(vm.state.value.choosing)
    }

    @Test
    fun `HQ-11 the book of a year is written and handed to the share dialog once`() {
        harvest.batches.value = listOf(batch("L26A01", "2026-07-01"))
        val vm = viewModel()

        vm.export(2026)

        assertEquals(2026, written?.year)
        assertEquals("/cache/harvest/operation-book-2026.pdf", vm.state.value.shareAddress)
        assertFalse(vm.state.value.working)
        vm.shown()
        assertNull(vm.state.value.shareAddress)
    }

    @Test
    fun `HQ-11 a year without batches, cleanings and treatments shows a message and writes no file`() {
        val vm = viewModel()

        vm.export(2020)

        assertEquals(2020, vm.state.value.emptyYear)
        assertNull(written)
        assertNull(vm.state.value.shareAddress)
        vm.shown()
        assertNull(vm.state.value.emptyYear)
    }

    @Test
    fun `HQ-11 a year with only cleanings has a book`() {
        cleanings.cleanings.value = listOf(HarvestCleaning(testMeta(), LocalDate.of(2026, 5, 1), setOf(CleaningItem.ROOM), emptySet(), "Spülmittel", null))
        val vm = viewModel()

        vm.export(2026)

        assertEquals(1, written?.cleanings?.size)
    }

    @Test
    fun `HQ-11 a file that could not be written says so`() {
        harvest.batches.value = listOf(batch("L26A01", "2026-07-01"))
        address = null
        val vm = viewModel()

        vm.export(2026)

        assertTrue(vm.state.value.exportFailed)
        assertNull(vm.state.value.shareAddress)
        vm.shown()
        assertFalse(vm.state.value.exportFailed)
    }
}
