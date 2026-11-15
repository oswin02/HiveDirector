package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [HarvestAnalysis] (HQ-03): each value as typed, comma or point, up to three decimals. */
data class HarvestAnalysisInput(
    val batchId: UUID,
    val date: LocalDate,
    val lab: String? = null,
    val values: Map<HoneyValue, String> = emptyMap(),
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestAnalysis> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val parsed = HoneyValue.entries.associateWith { parseMilli(values[it].orEmpty()) }
        parsed.values.filterIsInstance<Validated.Invalid>().forEach { invalid -> invalid.errors.forEach { check(false, it) } }
        val milli = parsed.mapValues { (_, result) -> (result as? Validated.Valid)?.value }
        val anyInvalid = parsed.values.any { it is Validated.Invalid }
        check(anyInvalid || milli.values.any { it != null }, ValidationError.ANALYSIS_EMPTY)
        thenBuild {
            HarvestAnalysis(
                meta = meta,
                batchId = batchId,
                date = date,
                lab = normalizeText(lab),
                waterMilli = milli[HoneyValue.WATER],
                hmfMilli = milli[HoneyValue.HMF],
                diastaseMilli = milli[HoneyValue.DIASTASE],
                sugarSumMilli = milli[HoneyValue.SUGAR_SUM],
                sucroseMilli = milli[HoneyValue.SUCROSE],
                insolubleMilli = milli[HoneyValue.INSOLUBLE],
                freeAcidsMilli = milli[HoneyValue.FREE_ACIDS],
                conductivityMilli = milli[HoneyValue.CONDUCTIVITY],
                notes = normalizeText(notes),
            )
        }
    }
}
