package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate
import java.util.UUID

/** Where the honey of a batch came from, for the operation book (HQ-11). */
sealed interface BookOrigin {
    data class Apiary(val id: UUID) : BookOrigin

    /** A colony that is deleted, had no hive then, or stood at an apiary that is deleted. */
    data object Unknown : BookOrigin

    /** An amount of the whole extractor, which names no colony. */
    data object NotRecorded : BookOrigin
}

/** Everything the operation book of a year is made from, all records live or deleted: the calculation leaves out the deleted ones. */
data class QualityBookInput(
    val batches: List<HarvestBatch>,
    val extractions: List<HarvestExtraction>,
    val entries: List<HarvestEntry>,
    val removals: List<HarvestRemoval>,
    val analyses: List<HarvestAnalysis>,
    val fillings: List<HarvestFilling>,
    val liquefactions: List<HarvestLiquefaction>,
    val cleanings: List<HarvestCleaning>,
    val treatments: List<Treatment>,
    val colonies: List<Colony>,
    val placements: List<ColonyPlacement>,
    val stays: List<HiveStay>,
    val apiaries: List<Apiary>,
)

/** A batch of the year with what the book shows of it. */
data class BookBatch(
    val batch: HarvestBatch,
    val extractions: List<HarvestExtraction>,
    val total: Grams,
    val origin: List<BookOrigin>,
    val analyses: List<HarvestAnalysis>,
    val fillings: List<HarvestFilling>,
    val liquefactions: List<HarvestLiquefaction>,
)

data class QualityBookReport(
    val year: Int,
    /** The live colonies with a hive on the day of the first extraction of the year; null without an extraction. */
    val colonies: Int?,
    val batches: List<BookBatch>,
    val treatments: List<Treatment>,
    val cleanings: List<HarvestCleaning>,
) {
    /** HQ-11: nothing to write down for the year. */
    val isEmpty: Boolean get() = batches.isEmpty() && treatments.isEmpty() && cleanings.isEmpty()
}

/** HQ-11, ADR 0074: the operation book of a year, calculated from the records, never stored. */
object QualityBook {
    /** The current year first, then the years with batches, cleanings or treatments, newest first, each once. */
    fun yearsOffered(input: QualityBookInput, today: LocalDate): List<Int> {
        val years = input.batches.filterNot { it.meta.isDeleted }.map { it.date.year } +
            input.cleanings.filterNot { it.meta.isDeleted }.map { it.date.year } +
            input.treatments.filterNot { it.meta.isDeleted }.map { it.date.year }
        return (listOf(today.year) + years.sortedDescending()).distinct()
    }

    fun of(year: Int, input: QualityBookInput): QualityBookReport {
        val batches = input.batches.filter { !it.meta.isDeleted && it.date.year == year }.sortedWith(compareBy({ it.date }, { it.code }))
        val liveExtractions = input.extractions.filterNot { it.meta.isDeleted }
        val liveEntries = input.entries.filterNot { it.meta.isDeleted }
        val book = batches.map { batch ->
            val extractions = liveExtractions.filter { it.batchId == batch.meta.id }.sortedBy { it.date }
            BookBatch(
                batch = batch,
                extractions = extractions,
                total = HarvestTotals.batchTotal(batch, liveEntries, extractions),
                origin = originOf(batch, extractions, liveEntries.filter { it.batchId == batch.meta.id }, input),
                analyses = input.analyses.filter { !it.meta.isDeleted && it.batchId == batch.meta.id }.sortedBy { it.date },
                fillings = input.fillings.filter { !it.meta.isDeleted && it.batchId == batch.meta.id }.sortedBy { it.date },
                liquefactions = input.liquefactions.filter { !it.meta.isDeleted && it.batchId == batch.meta.id }.sortedBy { it.date },
            )
        }
        val first = book.flatMap { it.extractions }.minOfOrNull { it.date }
        return QualityBookReport(
            year = year,
            colonies = first?.let { coloniesOn(it, input) },
            batches = book,
            treatments = input.treatments.filter { !it.meta.isDeleted && it.date.year == year }.sortedBy { it.date },
            cleanings = input.cleanings.filter { !it.meta.isDeleted && it.date.year == year }.sortedBy { it.date },
        )
    }

    /** The apiaries of the colonies that gave honey to the batch, on its date; the unknown and unrecorded ones last. */
    private fun originOf(batch: HarvestBatch, extractions: List<HarvestExtraction>, entries: List<HarvestEntry>, input: QualityBookInput): List<BookOrigin> {
        val extractionIds = extractions.map { it.meta.id }.toSet()
        val colonyIds = input.removals.filter { !it.meta.isDeleted && it.extractionId in extractionIds }.map { it.colonyId } + entries.mapNotNull { it.colonyId }
        val liveColonies = input.colonies.filterNot { it.meta.isDeleted }.map { it.meta.id }.toSet()
        val liveApiaries = input.apiaries.filterNot { it.meta.isDeleted }.map { it.meta.id }.toSet()
        val placements = input.placements.filterNot { it.meta.isDeleted }
        val stays = input.stays.filterNot { it.meta.isDeleted }
        val origins = colonyIds.distinct().map { colonyId ->
            val apiary = colonyId.takeIf { it in liveColonies }?.let { HiveStays.apiaryOfColony(it, batch.date, placements, stays) }
            if (apiary != null && apiary in liveApiaries) BookOrigin.Apiary(apiary) else BookOrigin.Unknown
        }.distinct()
        val notRecorded = if (entries.any { it.colonyId == null }) listOf(BookOrigin.NotRecorded) else emptyList()
        return origins.filterIsInstance<BookOrigin.Apiary>() + origins.filter { it == BookOrigin.Unknown } + notRecorded
    }

    private fun coloniesOn(date: LocalDate, input: QualityBookInput): Int {
        val live = input.colonies.filterNot { it.meta.isDeleted }.map { it.meta.id }.toSet()
        return input.placements.filter { !it.meta.isDeleted && it.colonyId in live && !it.from.isAfter(date) && (it.to == null || !it.to.isBefore(date)) }
            .map { it.colonyId }.distinct().size
    }
}
