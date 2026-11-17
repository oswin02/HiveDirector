package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.zip.ZipInputStream

// MO-09: the period, the CSV, the sums per category and month, the receipt names and the ZIP of the export.
class BookingExportTest {

    private val header = listOf("date", "type", "category", "subcategory", "description", "gross", "vat_rate", "net", "vat", "source", "receipts")

    private fun booking(
        category: BookingCategory,
        cents: Int,
        date: String,
        description: String? = null,
        vat: Int? = null,
        sub: UUID? = null,
    ) = Booking(testMeta(), category.type, LocalDate.parse(date), category, sub, cents, vat, description)

    private fun receipt(booking: Booking, position: Int, mime: String = Attachment.MIME_JPEG, hash: Char = 'a') = Attachment(
        testMeta(), null, null, AttachmentKind.RECEIPT, hash.toString().repeat(64), mime, 1_000, null, position, bookingId = booking.meta.id,
    )

    private fun plan(
        period: ExportPeriod,
        bookings: List<Booking>,
        receipts: Map<UUID, List<Attachment>> = emptyMap(),
        subs: Map<UUID, String> = emptyMap(),
        sales: List<SaleExportLine> = emptyList(),
    ) = BookingExport.plan(
        period, bookings, subs, receipts, header,
        category = { it.name.lowercase() }, type = { it.name.lowercase() }, source = "booking",
        sales = sales, saleSource = "sale",
    )

    @Test
    fun `MO-09 a period is a month, a quarter, a year or two dates, and holds the days between them`() {
        assertEquals(ExportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)), ExportPeriod.month(YearMonth.of(2026, 10)))
        assertEquals(ExportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)), ExportPeriod.quarter(YearMonth.of(2026, 11)))
        assertEquals(ExportPeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31)), ExportPeriod.quarter(YearMonth.of(2026, 1)))
        assertEquals(ExportPeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)), ExportPeriod.year(2026))
        val range = ExportPeriod(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 5))
        assertTrue(LocalDate.of(2026, 3, 5) in range)
        assertTrue(LocalDate.of(2026, 3, 4) !in range)
        assertTrue(LocalDate.of(2026, 3, 6) !in range)
    }

    @Test
    fun `MO-09 a period ends no earlier than it starts`() {
        assertThrows(IllegalArgumentException::class.java) { ExportPeriod(LocalDate.of(2026, 3, 6), LocalDate.of(2026, 3, 5)) }
    }

    @Test
    fun `MO-09 the file is named by its period`() {
        assertEquals("hivedirector-bookings-2026-10-01-2026-12-31.zip", ExportPeriod.quarter(YearMonth.of(2026, 10)).fileName)
    }

    @Test
    fun `MO-09 the CSV has one line per booking of the period, oldest first, with gross, rate, net and VAT`() {
        val late = booking(BookingCategory.HONEY_SALES, 55_000, "2026-10-20", "Hofladen, Brixen", vat = 100)
        val early = booking(BookingCategory.MATERIAL, 12_050, "2026-10-02", vat = 220)
        val outside = booking(BookingCategory.FEED, 9_900, "2026-11-01")

        val csv = plan(ExportPeriod.month(YearMonth.of(2026, 10)), listOf(late, outside, early)).csv.lines()

        assertEquals(header.joinToString(","), csv[0])
        assertEquals("2026-10-02,expense,material,,,120.50,22,98.77,21.73,booking,", csv[1])
        assertEquals("2026-10-20,income,honey_sales,,\"Hofladen, Brixen\",550.00,10,500.00,50.00,booking,", csv[2])
        assertEquals(3, csv.filter { it.isNotEmpty() }.size)
    }

    @Test
    fun `MO-09 a booking without a rate has no net and no VAT, and a subcategory shows by name`() {
        val sub = UUID(0, 5)
        val booking = booking(BookingCategory.MATERIAL, 1_000, "2026-10-02", sub = sub)

        val line = plan(ExportPeriod.year(2026), listOf(booking), subs = mapOf(sub to "Gläser")).csv.lines()[1]

        assertEquals("2026-10-02,expense,material,Gläser,,10.00,,,,booking,", line)
    }

    @Test
    fun `MO-09 a text that looks like a formula is made safe in the CSV`() {
        val line = plan(ExportPeriod.year(2026), listOf(booking(BookingCategory.OTHER_EXPENSE, 100, "2026-01-02", "=SUM(A1)"))).csv.lines()[1]

        assertTrue(line.contains(",'=SUM(A1),"), line)
    }

    @Test
    fun `MO-09 the receipts are named by the date of the booking and a running number, which the CSV names`() {
        val first = booking(BookingCategory.MATERIAL, 1_000, "2026-10-02")
        val second = booking(BookingCategory.FEED, 2_000, "2026-10-20")
        val receipts = mapOf(
            first.meta.id to listOf(receipt(first, 0, hash = 'a'), receipt(first, 1, Attachment.MIME_PDF, 'b')),
            second.meta.id to listOf(receipt(second, 0, hash = 'c')),
        )

        val result = plan(ExportPeriod.year(2026), listOf(second, first), receipts)

        assertEquals(
            listOf(ExportReceipt("2026-10-02-1.jpg", "a".repeat(64) + ".jpg"), ExportReceipt("2026-10-02-2.pdf", "b".repeat(64) + ".pdf"), ExportReceipt("2026-10-20-3.jpg", "c".repeat(64) + ".jpg")),
            result.receipts,
        )
        val lines = result.csv.lines()
        assertTrue(lines[1].endsWith(",booking,2026-10-02-1.jpg 2026-10-02-2.pdf"), lines[1])
        assertTrue(lines[2].endsWith(",booking,2026-10-20-3.jpg"), lines[2])
    }

    @Test
    fun `MO-09 only the receipts of the bookings in the period are taken, in the order of their positions`() {
        val inside = booking(BookingCategory.MATERIAL, 1_000, "2026-10-02")
        val outside = booking(BookingCategory.MATERIAL, 1_000, "2025-10-02")
        val receipts = mapOf(
            inside.meta.id to listOf(receipt(inside, 1, hash = 'b'), receipt(inside, 0, hash = 'a')),
            outside.meta.id to listOf(receipt(outside, 0, hash = 'c')),
        )

        val result = plan(ExportPeriod.year(2026), listOf(inside, outside), receipts)

        assertEquals(listOf("a".repeat(64) + ".jpg", "b".repeat(64) + ".jpg"), result.receipts.map { it.fileKey })
    }

    @Test
    fun `MO-09 the sums are listed per month and category, by month and then category, with the totals of the period`() {
        val bookings = listOf(
            booking(BookingCategory.MATERIAL, 12_000, "2026-10-12"),
            booking(BookingCategory.MATERIAL, 3_000, "2026-10-14"),
            booking(BookingCategory.HONEY_SALES, 50_000, "2026-10-20"),
            booking(BookingCategory.FEED, 8_000, "2026-11-02"),
            booking(BookingCategory.WAX, 1_000, "2025-12-31"),
        )

        val result = plan(ExportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 30)), bookings)

        assertEquals(
            listOf(
                MonthCategorySums(YearMonth.of(2026, 10), BookingCategory.HONEY_SALES, 50_000, 0),
                MonthCategorySums(YearMonth.of(2026, 10), BookingCategory.MATERIAL, 0, 15_000),
                MonthCategorySums(YearMonth.of(2026, 11), BookingCategory.FEED, 0, 8_000),
            ),
            result.summary,
        )
        assertEquals(BookingSums(50_000, 23_000), result.sums)
        assertEquals(27_000L, result.sums.resultCents)
    }

    @Test
    fun `MO-09 an empty period gives only the header and no sums`() {
        val result = plan(ExportPeriod.month(YearMonth.of(2026, 1)), emptyList())

        assertEquals(listOf(header.joinToString(",")), result.csv.lines().filter { it.isNotEmpty() })
        assertEquals(emptyList<MonthCategorySums>(), result.summary)
        assertEquals(BookingSums(0, 0), result.sums)
    }

    @Test
    fun `MO-09 the ZIP holds the files under their names, in the order given`() {
        val out = ByteArrayOutputStream()

        BookingZip.write(out, listOf("bookings.csv" to "a,b".encodeToByteArray(), "receipts/2026-10-02-1.jpg" to byteArrayOf(1, 2, 3)))

        val read = mutableListOf<Pair<String, List<Byte>>>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            generateSequence { zip.nextEntry }.forEach { read += it.name to zip.readBytes().toList() }
        }
        assertEquals(listOf("bookings.csv" to "a,b".encodeToByteArray().toList(), "receipts/2026-10-02-1.jpg" to listOf<Byte>(1, 2, 3)), read)
    }

    private fun saleLine(date: String, jars: Int?, grams: Int?, priceCents: Int, vat: Int? = null, product: String = "Blütenhonig 500 g", customer: String? = "Hofladen"): SaleExportLine {
        val sale = Sale(testMeta(), LocalDate.parse(date), null)
        val line = SaleLine(testMeta(), sale.meta.id, UUID(0, 2), UUID(0, 3), if (jars != null) 500 else null, jars, grams, priceCents, vat)
        return SaleExportLine(sale, line, product, customer)
    }

    @Test
    fun `MO-07 MO-09 a sale line is a line of income in the category honey sales, with its own rate, net and VAT`() {
        val result = plan(ExportPeriod.year(2026), emptyList(), sales = listOf(saleLine("2026-10-20", jars = 24, grams = null, priceCents = 650, vat = 100)))

        assertEquals("2026-10-20,income,honey_sales,,Blütenhonig 500 g (Hofladen),156.00,10,141.82,14.18,sale,", result.csv.lines()[1])
    }

    @Test
    fun `MO-09 a sale line of loose honey is the amount at the price per kilogram, and a sale without customer names the product only`() {
        val result = plan(ExportPeriod.year(2026), emptyList(), sales = listOf(saleLine("2026-10-20", jars = null, grams = 2_500, priceCents = 1_600, product = "Waldhonig lose", customer = null)))

        assertEquals("2026-10-20,income,honey_sales,,Waldhonig lose,40.00,,,,sale,", result.csv.lines()[1])
    }

    @Test
    fun `MO-09 sales and bookings are sorted by date together, sales outside the period stay out`() {
        val expense = booking(BookingCategory.MATERIAL, 1_000, "2026-10-10")
        val inside = saleLine("2026-10-05", jars = 1, grams = null, priceCents = 800)
        val outside = saleLine("2027-01-05", jars = 1, grams = null, priceCents = 800)

        val lines = plan(ExportPeriod.year(2026), listOf(expense), sales = listOf(outside, inside)).csv.lines().filter { it.isNotEmpty() }

        assertEquals(listOf("2026-10-05", "2026-10-10"), lines.drop(1).map { it.substringBefore(",") })
    }

    @Test
    fun `MO-09 the sums count the sales as income of honey sales`() {
        val result = plan(
            ExportPeriod.year(2026),
            listOf(booking(BookingCategory.HONEY_SALES, 5_000, "2026-10-12")),
            sales = listOf(saleLine("2026-10-20", jars = 2, grams = null, priceCents = 800), saleLine("2026-11-02", jars = 1, grams = null, priceCents = 800)),
        )

        assertEquals(
            listOf(MonthCategorySums(YearMonth.of(2026, 10), BookingCategory.HONEY_SALES, 6_600, 0), MonthCategorySums(YearMonth.of(2026, 11), BookingCategory.HONEY_SALES, 800, 0)),
            result.summary,
        )
        assertEquals(BookingSums(7_400, 0), result.sums)
    }
}

