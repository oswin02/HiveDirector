package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookBatch
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookOrigin
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyLimits
import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookReport
import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine

private const val DASH = "-"
private const val VALUES_PER_LINE = 4

/**
 * HQ-11: the lines of the operation book in two parts after the forms of the Qualitätszeichen: the producer register and
 * the operation book of the hygiene. The layout is tested without a device.
 */
internal object QualityBookLines {
    fun of(report: QualityBookReport, context: BookContext): List<PdfLine> = buildList {
        val year = report.year
        add(PdfLine.Title(context.text(BookText.TITLE, year)))
        add(PdfLine.Note(context.text(BookText.NOTE)))
        add(PdfLine.Gap)
        producer(report, context)
        add(PdfLine.Gap)
        hygiene(report, context)
    }

    private fun MutableList<PdfLine>.producer(report: QualityBookReport, context: BookContext) {
        add(PdfLine.SectionTitle(context.text(BookText.PRODUCER_PART, report.year)))
        add(PdfLine.Note(report.colonies?.let { context.text(BookText.COLONIES, it) } ?: context.text(BookText.COLONIES_NONE)))
        if (report.batches.isEmpty()) add(PdfLine.Note(context.text(BookText.NOTHING)))
        report.batches.forEach { batch(it, context) }
        add(PdfLine.Gap)
        add(PdfLine.SectionTitle(context.text(BookText.TREATMENTS)))
        if (report.treatments.isEmpty()) {
            add(PdfLine.Note(context.text(BookText.NOTHING)))
        } else {
            add(PdfLine.ColumnHeader(context.text(BookText.TREATMENT_HEADER).split('|')))
            report.treatments.forEach { add(PdfLine.Row(listOf(context.date(it.date), context.colony(it.colonyId), it.product))) }
        }
        add(PdfLine.Gap)
        add(PdfLine.Note(context.text(BookText.SIGNATURE)))
    }

    private fun MutableList<PdfLine>.batch(book: BookBatch, context: BookContext) {
        val batch = book.batch
        add(PdfLine.Gap)
        add(PdfLine.SectionTitle(context.text(BookText.LOT, batch.code, context.date(batch.date))))
        batch.honeyType?.let { add(PdfLine.Note(context.text(BookText.HONEY_TYPE, it))) }
        val mark = context.text(if (batch.qualityMark) BookText.QUALITY_MARK_YES else BookText.QUALITY_MARK_NO)
        add(PdfLine.Note(context.text(BookText.KIND, batch.qualityClass?.let(context::qualityClass) ?: DASH, mark)))
        add(PdfLine.Note(context.text(BookText.ORIGIN, book.origin.joinToString(", ") { origin(it, context) }.ifEmpty { DASH })))
        add(PdfLine.Note(context.text(BookText.TOTAL, context.kilograms(book.total))))
        if (book.extractions.isNotEmpty()) {
            add(PdfLine.ColumnHeader(context.text(BookText.EXTRACTION_HEADER).split('|')))
            book.extractions.forEach {
                add(PdfLine.Row(listOf(context.date(it.date), context.person(it.personId), context.kilograms(it.amount), it.waterMilli?.let(context::milli) ?: DASH)))
            }
        }
        book.analyses.forEach { analysis(it, book, context) }
        if (book.fillings.isNotEmpty()) {
            add(PdfLine.ColumnHeader(context.text(BookText.FILLING_HEADER).split('|')))
            book.fillings.forEach {
                val labels = if (it.labelFrom != null && it.labelTo != null) "${it.labelFrom}-${it.labelTo}" else DASH
                add(PdfLine.Row(listOf(context.date(it.date), it.jars.toString(), it.jarGrams?.toString() ?: DASH, labels)))
            }
        }
    }

    private fun origin(origin: BookOrigin, context: BookContext): String = when (origin) {
        is BookOrigin.Apiary -> context.apiary(origin.id)
        BookOrigin.Unknown -> context.text(BookText.ORIGIN_UNKNOWN)
        BookOrigin.NotRecorded -> context.text(BookText.ORIGIN_NOT_RECORDED)
    }

    /** The analysis with its date and lab, then its values in groups of [VALUES_PER_LINE], each with its verdict (HQ-04). */
    private fun MutableList<PdfLine>.analysis(analysis: HarvestAnalysis, book: BookBatch, context: BookContext) {
        add(PdfLine.Note(context.text(BookText.ANALYSIS, context.date(analysis.date), analysis.lab ?: DASH)))
        val batch = book.batch
        analysis.values().entries.chunked(VALUES_PER_LINE).forEach { chunk ->
            val line = chunk.joinToString("   ") { (value, milli) ->
                val verdict = HoneyLimits.verdict(value, milli, batch.qualityClass, batch.qualityMark)
                context.text(BookText.ANALYSIS_VALUE, context.honeyValue(value), context.milli(milli), context.verdict(verdict))
            }
            add(PdfLine.Note(line))
        }
    }

    private fun MutableList<PdfLine>.hygiene(report: QualityBookReport, context: BookContext) {
        add(PdfLine.SectionTitle(context.text(BookText.HYGIENE_PART, report.year)))
        add(PdfLine.Gap)
        add(PdfLine.SectionTitle(context.text(BookText.CLEANINGS)))
        if (report.cleanings.isEmpty()) {
            add(PdfLine.Note(context.text(BookText.NOTHING)))
        } else {
            add(PdfLine.ColumnHeader(context.text(BookText.CLEANING_HEADER).split('|')))
            // The items go on lines of the full width below the row, so neither they nor the agent are cut off in a table cell.
            report.cleanings.forEach { cleaning ->
                val agent = cleaning.agent?.takeIf { cleaning.cleaned.isNotEmpty() } ?: DASH
                add(PdfLine.Row(listOf(context.date(cleaning.date), agent, context.person(cleaning.personId))))
                val cleaned = CleaningItem.entries.filter { it in cleaning.cleaned }.joinToString(", ") { context.cleaningItem(it) }
                if (cleaned.isNotEmpty()) add(PdfLine.Note(context.text(BookText.CLEANED, cleaned)))
                val checked = CleaningCheck.entries.filter { it in cleaning.checked }.joinToString(", ") { context.cleaningCheck(it) }
                if (checked.isNotEmpty()) add(PdfLine.Note(context.text(BookText.CHECKED, checked)))
            }
        }
        add(PdfLine.Gap)
        add(PdfLine.SectionTitle(context.text(BookText.LIQUEFACTIONS)))
        val liquefactions = report.batches.flatMap { book -> book.liquefactions.map { book.batch.code to it } }.sortedBy { it.second.date }
        if (liquefactions.isEmpty()) {
            add(PdfLine.Note(context.text(BookText.NOTHING)))
        } else {
            add(PdfLine.ColumnHeader(context.text(BookText.LIQUEFACTION_HEADER).split('|')))
            liquefactions.forEach { (code, it) ->
                add(PdfLine.Row(listOf(context.date(it.date), code, context.milli(it.honeyCelsius * 1000), it.device ?: DASH, it.deviceCelsius?.let { c -> context.milli(c * 1000) } ?: DASH)))
            }
        }
        add(PdfLine.Gap)
        add(PdfLine.Note(context.text(BookText.SIGNATURE)))
    }

    /**
     * Splits the lines over pages of at most [perPage] lines. A page never ends with a heading, a column header or a gap, and a
     * page never starts with a gap, so a heading is not left alone at the foot of a page.
     */
    fun pages(lines: List<PdfLine>, perPage: Int): List<List<PdfLine>> {
        val pages = mutableListOf<List<PdfLine>>()
        var rest = lines
        while (rest.isNotEmpty()) {
            var take = minOf(perPage, rest.size)
            while (take > 1 && take < rest.size && rest[take - 1].let { it is PdfLine.SectionTitle || it is PdfLine.ColumnHeader || it == PdfLine.Gap }) take--
            pages += rest.take(take)
            rest = rest.drop(take).dropWhile { it == PdfLine.Gap }
        }
        return pages.ifEmpty { listOf(emptyList()) }
    }
}
