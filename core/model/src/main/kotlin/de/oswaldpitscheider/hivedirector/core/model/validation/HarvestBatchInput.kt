package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate

/** Raw form values of a [HarvestBatch]. Uniqueness of the code (HV-02) is checked by the repository. */
data class HarvestBatchInput(
    val code: String? = null,
    val date: LocalDate,
    val extractorName: String? = null,
    val honeyType: String? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<HarvestBatch> = validate {
        val code = normalizeText(code)
        check(code != null, ValidationError.BATCH_CODE_MISSING)
        thenBuild {
            HarvestBatch(
                meta = meta,
                code = code!!,
                date = date,
                extractorName = normalizeText(extractorName),
                honeyType = normalizeText(honeyType),
                notes = normalizeText(notes),
            )
        }
    }
}
