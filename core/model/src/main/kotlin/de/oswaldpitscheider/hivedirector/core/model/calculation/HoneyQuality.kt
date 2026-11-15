package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import java.math.BigInteger
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Month

/** Verdicts and hints of the honey quality (HQ-04, HQ-05, HQ-18, HQ-19), calculated, never stored. */
object HoneyQuality {
    /** HQ-04: the live analysis with the latest date, then the latest change. */
    fun latest(analyses: List<HarvestAnalysis>): HarvestAnalysis? =
        analyses.filter { !it.meta.isDeleted }.maxWithOrNull(compareBy<HarvestAnalysis> { it.date }.thenBy { it.meta.updatedAt })

    /** HQ-04: how many values of [analysis] are outside the limits for the class and the mark of [batch]. */
    fun outsideLimits(analysis: HarvestAnalysis, batch: HarvestBatch): Int =
        analysis.values().count { (value, milli) ->
            HoneyLimits.verdict(value, milli, batch.qualityClass, batch.qualityMark).let { it == Verdict.TOO_HIGH || it == Verdict.TOO_LOW }
        }

    /**
     * HQ-05: a batch with the mark has no live analysis dated in its own year. For the current year the hint waits until
     * 1 October, as the analysis is usually done after the season.
     */
    fun analysisMissing(batch: HarvestBatch, analyses: List<HarvestAnalysis>, today: LocalDate): Boolean {
        if (!batch.qualityMark) return false
        val year = batch.date.year
        if (year == today.year && today < LocalDate.of(year, Month.OCTOBER, 1)) return false
        return analyses.none { it.batchId == batch.meta.id && !it.meta.isDeleted && it.date.year == year }
    }

    /** HQ-18: a water content against the water limit of the batch. */
    fun waterVerdict(waterMilli: Int, batch: HarvestBatch): Verdict =
        HoneyLimits.verdict(HoneyValue.WATER, waterMilli, batch.qualityClass, batch.qualityMark)

    /**
     * HQ-19: the mean water content of the live extractions, weighted by their amounts and rounded half up; null with
     * fewer than two extractions or when one has no value.
     */
    fun meanWater(extractions: List<HarvestExtraction>): Int? {
        val live = extractions.filter { !it.meta.isDeleted }
        if (live.size < 2 || live.any { it.waterMilli == null }) return null
        val weight = live.fold(BigInteger.ZERO) { sum, e -> sum + e.amount.value.toBigInteger() }
        if (weight.signum() == 0) return null
        val total = live.fold(BigInteger.ZERO) { sum, e -> sum + e.amount.value.toBigInteger() * e.waterMilli!!.toBigInteger() }
        return total.toBigDecimal().divide(weight.toBigDecimal(), 0, RoundingMode.HALF_UP).toInt()
    }

    /** HQ-08: the live fillings with label numbers that share a number with [filling]; [filling] itself is not one of them. */
    fun labelOverlaps(filling: HarvestFilling, others: List<HarvestFilling>): List<HarvestFilling> {
        val from = filling.labelFrom ?: return emptyList()
        val to = filling.labelTo ?: return emptyList()
        return others.filter { other ->
            !other.meta.isDeleted && other.meta.id != filling.meta.id &&
                other.labelFrom != null && other.labelTo != null && other.labelFrom <= to && from <= other.labelTo
        }
    }

    /** HQ-09: the honey of the Pflichtenheft is not heated above this temperature. */
    const val HEAT_LIMIT_CELSIUS = 40

    fun aboveHeatLimit(honeyCelsius: Int): Boolean = honeyCelsius > HEAT_LIMIT_CELSIUS

    /** HQ-09: a batch with the mark whose honey was heated above [HEAT_LIMIT_CELSIUS] at least once. */
    fun heatedTooHigh(batch: HarvestBatch, liquefactions: List<HarvestLiquefaction>): Boolean =
        batch.qualityMark && liquefactions.any { !it.meta.isDeleted && it.batchId == batch.meta.id && aboveHeatLimit(it.honeyCelsius) }

    /**
     * HQ-10: a batch with the mark whose honey is still in its container and whose oldest extraction, or its own date
     * without one, is more than two years back. A batch in no container is not checked.
     */
    fun storedTooLong(batch: HarvestBatch, extractions: List<HarvestExtraction>, today: LocalDate): Boolean {
        if (!batch.qualityMark || batch.containerId == null || batch.emptiedOn != null) return false
        val oldest = extractions.filter { !it.meta.isDeleted && it.batchId == batch.meta.id }.minOfOrNull { it.date } ?: batch.date
        return oldest.isBefore(today.minusYears(STORAGE_YEARS))
    }

    private const val STORAGE_YEARS = 2L

    /** HQ-15: the live cleanings of a day. */
    fun cleaningsOn(date: LocalDate, cleanings: List<HarvestCleaning>): List<HarvestCleaning> = cleanings.filter { !it.meta.isDeleted && it.date == date }

    /** HQ-16: neither the room nor the equipment was cleaned on [date]. */
    fun cleaningMissing(date: LocalDate, cleanings: List<HarvestCleaning>): Boolean =
        cleaningsOn(date, cleanings).none { CleaningItem.ROOM in it.cleaned || CleaningItem.EQUIPMENT in it.cleaned }

    /** HQ-14: the agents of earlier cleanings, the latest first, each once ignoring case. */
    fun agentsOffered(cleanings: List<HarvestCleaning>): List<String> =
        cleanings.filter { !it.meta.isDeleted }.sortedByDescending { it.date }.mapNotNull { it.agent?.trim()?.takeIf(String::isNotEmpty) }.distinctBy { it.lowercase() }
}