package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.time.YearMonth

/** Remembers the periods it was asked for; [result] is the address of the file, or null for a failure. */
private class FakeBookingExporter(var result: String? = "/cache/money/export.zip") : BookingExporter {
    val periods = mutableListOf<ExportPeriod>()

    override suspend fun export(period: ExportPeriod): String? {
        periods += period
        return result
    }
}

// MO-09: the choice of the period and the hand-over of the file.
class MoneyExportViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val exporter = FakeBookingExporter()
    private val viewModel by lazy {
        MoneyListViewModel(FakeBookingRepository(), de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository(), FakeSettingsRepository().apply { businessFolder.value = "content://business" }, TEST_CLOCK, TEST_ZONE, exporter)
    }
    private val state get() = viewModel.state.value

    @Test
    fun `MO-09 the export starts with the month that is shown`() {
        viewModel.previous()

        viewModel.startExport()

        val dialog = state.export!!
        assertEquals(ExportKind.MONTH, dialog.kind)
        assertEquals(ExportPeriod.month(YearMonth.of(2026, 9)), dialog.period)
    }

    @Test
    fun `MO-09 a quarter or a year holds the month that is shown`() {
        viewModel.startExport()

        viewModel.setExportKind(ExportKind.QUARTER)
        assertEquals(ExportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)), state.export!!.period)

        viewModel.setExportKind(ExportKind.YEAR)
        assertEquals(ExportPeriod.year(2026), state.export!!.period)
    }

    @Test
    fun `MO-09 two dates give the period, and a period that ends before it starts gives none`() {
        viewModel.startExport()
        viewModel.setExportKind(ExportKind.RANGE)
        assertEquals(ExportPeriod.month(YearMonth.of(2026, 10)), state.export!!.period)

        viewModel.setExportRange(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 4, 2))
        assertEquals(ExportPeriod(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 4, 2)), state.export!!.period)

        viewModel.setExportRange(LocalDate.of(2026, 4, 3), LocalDate.of(2026, 4, 2))
        assertNull(state.export!!.period)
        viewModel.runExport()
        assertTrue(exporter.periods.isEmpty())
    }

    @Test
    fun `MO-09 exporting hands the file to the share sheet once, and the dialog closes`() {
        viewModel.startExport()
        viewModel.setExportKind(ExportKind.YEAR)

        viewModel.runExport()

        assertEquals(listOf(ExportPeriod.year(2026)), exporter.periods)
        assertEquals("/cache/money/export.zip", state.shareAddress)
        assertNull(state.export)
        assertFalse(state.exporting)

        viewModel.shared()
        assertNull(state.shareAddress)
    }

    @Test
    fun `MO-09 a failed export says so, once`() {
        exporter.result = null
        viewModel.startExport()

        viewModel.runExport()

        assertTrue(state.exportFailed)
        assertNull(state.shareAddress)
        viewModel.exportFailedShown()
        assertFalse(state.exportFailed)
    }

    @Test
    fun `MO-09 cancelling closes the dialog and exports nothing`() {
        viewModel.startExport()

        viewModel.cancelExport()

        assertNull(state.export)
        assertTrue(exporter.periods.isEmpty())
    }
}
