package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import java.io.OutputStream
import java.time.YearMonth
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** MO-09: the sums of one category in one month; a category is income or expense, so one of the two sums is zero. */
data class MonthCategorySums(val month: YearMonth, val category: BookingCategory, val incomeCents: Long, val expenseCents: Long)

/** MO-09: a receipt file of the export: its name in the ZIP and the key of its file on the device. */
data class ExportReceipt(val name: String, val fileKey: String)

/** MO-09: what an export holds, worked out before anything is written. */
data class BookingExportPlan(
    val csv: String,
    val summary: List<MonthCategorySums>,
    val sums: BookingSums,
    val receipts: List<ExportReceipt>,
)

/** MO-09, ADR 0075: the CSV table, the sums for the PDF report and the receipt names of the bookings of a period. */
object BookingExport {
    /**
     * [header] names the columns date, type, category, subcategory, description, gross, VAT rate, net, VAT, source and
     * receipts. [source] is the text of the source column of a booking. Amounts are written with a point and two
     * decimals, so any program reads them; the app knows no tax regime.
     */
    fun plan(
        period: ExportPeriod,
        bookings: List<Booking>,
        subcategories: Map<UUID, String>,
        receipts: Map<UUID, List<Attachment>>,
        header: List<String>,
        category: (BookingCategory) -> String,
        type: (BookingType) -> String,
        source: String,
    ): BookingExportPlan {
        val inPeriod = bookings.filter { !it.meta.isDeleted && it.date in period }
            .sortedWith(compareBy<Booking> { it.date }.thenBy { it.meta.updatedAt })
        val planned = mutableListOf<ExportReceipt>()
        val csv = buildString {
            appendLine(header.joinToString(",") { Csv.field(it) })
            inPeriod.forEach { booking ->
                val names = receipts[booking.meta.id].orEmpty().filter { !it.meta.isDeleted }.sortedBy { it.position }.map { attachment ->
                    val name = "${booking.date}-${planned.size + 1}.${if (attachment.mimeType == Attachment.MIME_PDF) "pdf" else "jpg"}"
                    planned += ExportReceipt(name, attachment.fileKey)
                    name
                }
                val parts = booking.vatPermille?.let { VatAmounts.of(booking.amountCents, it) }
                val columns = listOf(
                    booking.date.toString(),
                    Csv.field(type(booking.type)),
                    Csv.field(category(booking.category)),
                    Csv.field(booking.subcategoryId?.let(subcategories::get).orEmpty()),
                    Csv.field(booking.description.orEmpty()),
                    euros(booking.amountCents),
                    booking.vatPermille?.let(::percent).orEmpty(),
                    parts?.let { euros(it.netCents) }.orEmpty(),
                    parts?.let { euros(it.vatCents) }.orEmpty(),
                    Csv.field(source),
                    Csv.field(names.joinToString(" ")),
                )
                appendLine(columns.joinToString(","))
            }
        }
        val summary = inPeriod.groupBy { YearMonth.from(it.date) to it.category }
            .map { (key, list) ->
                MonthCategorySums(key.first, key.second, list.filter { it.type == BookingType.INCOME }.sumOf { it.amountCents.toLong() }, list.filter { it.type == BookingType.EXPENSE }.sumOf { it.amountCents.toLong() })
            }
            .sortedWith(compareBy({ it.month }, { it.category.ordinal }))
        return BookingExportPlan(csv, summary, BookingTotals.of(inPeriod), planned)
    }

    private fun euros(cents: Int): String = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

    /** A rate in tenths of a percent: "10" for 100, "4.5" for 45. */
    private fun percent(permille: Int): String = if (permille % 10 == 0) (permille / 10).toString() else "${permille / 10}.${permille % 10}"
}

/** MO-09: writes files into a ZIP archive in the order given. */
object BookingZip {
    fun write(out: OutputStream, files: List<Pair<String, ByteArray>>) {
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }
}
