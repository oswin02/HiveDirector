package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookBatch
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookOrigin
import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookReport
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// HQ-11: the lines of the operation book, in two parts after the forms of the Qualitätszeichen.
class QualityBookLinesTest {

    /** Texts that name their key and arguments, so the tests read the structure and not the wording. */
    private val context = object : BookContext {
        override fun text(key: BookText, vararg args: Any) = if (args.isEmpty()) key.name else key.name + args.joinToString(prefix = "(", postfix = ")")
        override fun person(id: UUID?) = id?.let { "P" } ?: "-"
        override fun apiary(id: UUID) = "A"
        override fun colony(id: UUID) = "C"
        override fun date(date: LocalDate) = date.toString()
        override fun milli(value: Int) = (value / 1000.0).toString()
        override fun kilograms(grams: Grams) = (grams.value / 1000.0).toString()
        override fun cleaningItem(item: CleaningItem) = item.name
        override fun cleaningCheck(check: CleaningCheck) = check.name
        override fun qualityClass(qualityClass: QualityClass) = qualityClass.name
        override fun honeyValue(value: HoneyValue) = value.name
        override fun verdict(verdict: Verdict) = verdict.name
    }

    private val record = batch("2026-07-A", "2026-07-01").copy(honeyType = "Blüte", qualityClass = QualityClass.HEATHER, qualityMark = true)
    private val apiaryId = UUID(0, 21)
    private val extraction = HarvestExtraction(testMeta(), record.meta.id, LocalDate.of(2026, 7, 12), UUID(0, 11), Grams(38_500), waterMilli = 17_250)
    private val analysis = HarvestAnalysis(testMeta(), record.meta.id, LocalDate.of(2026, 9, 15), "Labor Laimburg", waterMilli = 17_400, hmfMilli = 4_500)
    private val filling = HarvestFilling(testMeta(), record.meta.id, LocalDate.of(2026, 7, 20), 40, 1001, 1040, 500)
    private val liquefaction = HarvestLiquefaction(testMeta(), record.meta.id, LocalDate.of(2026, 8, 5), 38, "Auftaugerät A", 45)
    private val cleaning = HarvestCleaning(
        testMeta(), LocalDate.of(2026, 7, 12), setOf(CleaningItem.ROOM, CleaningItem.EQUIPMENT), setOf(CleaningCheck.RUST, CleaningCheck.LIDS), "Geschirrspülmittel", null,
    )
    private val treatment = Treatment(testMeta(), UUID(0, 3), LocalDate.of(2026, 7, 20), product = "Oxalsäure", withdrawalDays = 0)

    private val book = BookBatch(
        batch = record,
        extractions = listOf(extraction),
        total = Grams(51_000),
        origin = listOf(BookOrigin.Apiary(apiaryId), BookOrigin.Unknown, BookOrigin.NotRecorded),
        analyses = listOf(analysis),
        fillings = listOf(filling),
        liquefactions = listOf(liquefaction),
    )
    private val report = QualityBookReport(2026, 12, listOf(book), listOf(treatment), listOf(cleaning))

    private fun texts(lines: List<PdfLine>): List<String> = lines.map {
        when (it) {
            is PdfLine.Title -> it.text
            is PdfLine.Note -> it.text
            is PdfLine.SectionTitle -> it.text
            is PdfLine.ColumnHeader -> it.cells.joinToString("|")
            is PdfLine.Row -> it.cells.joinToString("|")
            PdfLine.Gap -> ""
        }
    }

    @Test
    fun `HQ-11 the book has a title and two parts, each with a line for the signature`() {
        val all = texts(QualityBookLines.of(report, context))

        assertEquals("TITLE(2026)", all.first())
        val producer = all.indexOf("PRODUCER_PART(2026)")
        val hygiene = all.indexOf("HYGIENE_PART(2026)")
        assertTrue(producer in 1 until hygiene)
        assertEquals(2, all.count { it == "SIGNATURE" })
        assertTrue(all.lastIndexOf("SIGNATURE") > hygiene && all.indexOf("SIGNATURE") in producer until hygiene)
    }

    @Test
    fun `HQ-11 the producer register names the colonies and shows each batch with its lot, kind, origin and total`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue("COLONIES(12)" in all)
        assertTrue("LOT(2026-07-A, 2026-07-01)" in all)
        assertTrue("HONEY_TYPE(Blüte)" in all)
        assertTrue(all.any { it.startsWith("KIND(") && "HEATHER" in it && "MARK_YES" in it })
        assertTrue(all.any { it.startsWith("ORIGIN(") && "A" in it && "ORIGIN_UNKNOWN" in it && "ORIGIN_NOT_RECORDED" in it })
        assertTrue("TOTAL(51.0)" in all)
    }

    @Test
    fun `HQ-11 the extractions show date, person, kg and the water content`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue("2026-07-12|P|38.5|17.25" in all)
    }

    @Test
    fun `HQ-11 an extraction without a water content shows a dash`() {
        val plain = report.copy(batches = listOf(book.copy(extractions = listOf(extraction.copy(waterMilli = null)))))

        assertTrue("2026-07-12|P|38.5|-" in texts(QualityBookLines.of(plain, context)))
    }

    @Test
    fun `HQ-11 the analyses show every value with its verdict`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue(all.any { it.startsWith("ANALYSIS(2026-09-15, Labor Laimburg)") })
        assertTrue(all.any { "WATER" in it && "17.4" in it && "WITHIN" in it })
        assertTrue(all.any { "HMF" in it && "4.5" in it })
    }

    @Test
    fun `HQ-11 the fillings show date, jars, jar size and label numbers`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue("2026-07-20|40|500|1001-1040" in all)
    }

    @Test
    fun `HQ-11 the treatments of the year are listed with date, colony and product`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue("2026-07-20|C|Oxalsäure" in all)
    }

    @Test
    fun `HQ-11 the hygiene part lists the cleanings with the agent and the re-liquefyings`() {
        val all = texts(QualityBookLines.of(report, context))

        assertTrue("2026-07-12|Geschirrspülmittel|-" in all)
        assertTrue("CLEANED(ROOM, EQUIPMENT)" in all)
        assertTrue("CHECKED(RUST, LIDS)" in all)
        assertTrue("2026-08-05|2026-07-A|38.0|Auftaugerät A|45.0" in all)
    }

    @Test
    fun `HQ-11 the agent and the items of a cleaning are not cut off in a narrow table cell`() {
        val full = cleaning.copy(cleaned = CleaningItem.entries.toSet(), checked = CleaningCheck.entries.toSet())
        val lines = QualityBookLines.of(report.copy(cleanings = listOf(full)), context)

        val row = lines.filterIsInstance<PdfLine.Row>().single { it.cells.first() == "2026-07-12" && it.cells.size == 3 }
        assertEquals(listOf("2026-07-12", "Geschirrspülmittel", "-"), row.cells)
        val notes = lines.filterIsInstance<PdfLine.Note>().map { it.text }
        assertTrue(notes.any { it.startsWith("CLEANED(") && CleaningItem.entries.all { item -> item.name in it } })
        assertTrue(notes.any { it.startsWith("CHECKED(") && CleaningCheck.entries.all { check -> check.name in it } })
    }

    @Test
    fun `HQ-11 a cleaning with only checks shows no agent and no cleaned items`() {
        val checks = cleaning.copy(cleaned = emptySet(), agent = null)
        val all = texts(QualityBookLines.of(report.copy(cleanings = listOf(checks)), context))

        assertTrue("2026-07-12|-|-" in all)
        assertFalse(all.any { it.startsWith("CLEANED(") })
        assertTrue("CHECKED(RUST, LIDS)" in all)
    }

    @Test
    fun `HQ-11 a part without records says so`() {
        val empty = QualityBookReport(2026, null, emptyList(), emptyList(), emptyList())
        val all = texts(QualityBookLines.of(empty, context))

        assertTrue("COLONIES_NONE" in all)
        assertEquals(4, all.count { it == "NOTHING" })
    }

    @Test
    fun `HQ-11 the pages hold all lines, none too many, and no page ends with a heading`() {
        val many = report.copy(batches = List(12) { book.copy(batch = record.copy(meta = testMeta(), code = "L$it")) })
        val lines = QualityBookLines.of(many, context)

        val pages = QualityBookLines.pages(lines, perPage = 20)

        assertTrue(pages.size > 1)
        assertTrue(pages.all { it.size <= 20 })
        // The gaps at a page break are dropped, everything else is kept in order.
        assertEquals(lines.filter { it != PdfLine.Gap }, pages.flatten().filter { it != PdfLine.Gap })
        assertFalse(pages.any { page -> page.last() is PdfLine.SectionTitle || page.last() is PdfLine.ColumnHeader || page.last() == PdfLine.Gap })
    }

    @Test
    fun `HQ-11 a page of lines is never empty, also for a book of few lines`() {
        val pages = QualityBookLines.pages(listOf(PdfLine.Title("x")), perPage = 20)

        assertEquals(1, pages.size)
    }
}
