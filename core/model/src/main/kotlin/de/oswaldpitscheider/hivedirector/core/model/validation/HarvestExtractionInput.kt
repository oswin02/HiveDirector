package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [HarvestExtraction] (HV-22); the amount is typed in kg (HV-04). */
data class HarvestExtractionInput(
    val batchId: UUID,
    val date: LocalDate,
    val personId: UUID? = null,
    val amountKg: String = "",
    /** HQ-17: optional, in % with up to two decimals. */
    val water: String = "",
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestExtraction> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val amount = accept(parseKilograms(amountKg))
        val water = parseWater(water)
        val waterMilli = (water as? Validated.Valid)?.value
        if (water is Validated.Invalid) water.errors.forEach { check(false, it) }
        thenBuild { HarvestExtraction(meta, batchId, date, personId, amount.value, waterMilli) }
    }
}

private val WATER_RANGE = 5_000..40_000

/** HQ-17: a water content from 5 to 40 % with up to two decimals, in % × 1000; blank is no value. */
fun parseWater(text: String): Validated<Int?> = when (val parsed = parseMilli(text, maxDecimals = 2)) {
    is Validated.Invalid -> parsed
    is Validated.Valid -> if (parsed.value == null || parsed.value in WATER_RANGE) parsed else Validated.Invalid(setOf(ValidationError.WATER_OUT_OF_RANGE))
}
