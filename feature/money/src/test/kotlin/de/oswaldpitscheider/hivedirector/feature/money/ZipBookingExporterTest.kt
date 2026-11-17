package de.oswaldpitscheider.hivedirector.feature.money

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.zip.ZipFile

// MO-09, MO-10, MO-12: the ZIP of the bookings as the phone writes it.
@RunWith(AndroidJUnit4::class)
class ZipBookingExporterTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val bookings = FakeBookingRepository()
    private val products = FakeProductRepository()
    private val log = FakeErrorLog()
    private val exporter = ZipBookingExporter(
        context, bookings, FakeSaleRepository(products), products, FakeCustomerRepository(), FakeAttachmentRepository(), FakeAttachmentFiles(), log,
        // The PDF is drawn by the device; its pages are tested in BookingPdfPagesTest.
        writePdf = { file, pages -> file.writeText("${pages.size} pages") },
    )

    @Test
    fun `MO-09 MO-12 the export writes the ZIP with the table and the report and adds a step without content`() = runBlocking {
        bookings.bookings.value = listOf(
            Booking(testMeta(), BookingType.EXPENSE, LocalDate.of(2026, 11, 3), BookingCategory.MATERIAL, null, 11_000, description = "Gläser vom Händler"),
        )

        val path = exporter.export(ExportPeriod.month(YearMonth.of(2026, 11)))

        assertNotNull(path)
        val names = ZipFile(File(path!!)).use { zip -> zip.entries().toList().map { it.name } }
        assertEquals(listOf("bookings.csv", "report.pdf"), names)
        // MO-12: the step names the action only, nothing of the bookings.
        assertEquals(listOf(Steps.BOOKINGS_EXPORTED), log.steps)
        assertTrue(log.steps.none { it.contains("Gläser") || it.contains("110") })
        assertTrue(log.errors.isEmpty())
    }

    @Test
    fun `MO-10 the line of the list and the report says that the app writes no invoices and makes no tax return`() {
        val note = context.getString(R.string.money_note)

        assertTrue(note.contains("writes no invoices"))
        assertTrue(note.contains("no tax return"))
    }
}
