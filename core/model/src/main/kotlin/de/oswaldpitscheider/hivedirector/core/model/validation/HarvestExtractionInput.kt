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
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestExtraction> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val amount = accept(parseKilograms(amountKg))
        thenBuild { HarvestExtraction(meta, batchId, date, personId, amount.value) }
    }
}
