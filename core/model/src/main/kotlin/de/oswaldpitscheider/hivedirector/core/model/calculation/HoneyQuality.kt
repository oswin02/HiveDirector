package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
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
}
