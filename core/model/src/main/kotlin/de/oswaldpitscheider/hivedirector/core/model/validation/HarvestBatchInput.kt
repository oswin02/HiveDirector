package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [HarvestBatch]. Uniqueness of the code (HV-02) is checked by the repository. */
data class HarvestBatchInput(
    val code: String? = null,
    val date: LocalDate,
    val extractorName: String? = null,
    val honeyType: String? = null,
    val notes: String? = null,
    val containerId: UUID? = null,
    val emptiedOn: LocalDate? = null,
    val qualityClass: QualityClass? = null,
    val qualityMark: Boolean = false,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HarvestBatch> = validate {
        val code = required(normalizeText(code), ValidationError.BATCH_CODE_MISSING)
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE) // HV-11
        // HV-27: emptied on a day that has come, not before the batch was started.
        check(emptiedOn == null || !emptiedOn.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(emptiedOn == null || !emptiedOn.isBefore(date), ValidationError.END_BEFORE_START)
        thenBuild {
            HarvestBatch(
                meta = meta,
                code = code.value,
                date = date,
                extractorName = normalizeText(extractorName),
                honeyType = normalizeText(honeyType),
                notes = normalizeText(notes),
                containerId = containerId,
                emptiedOn = emptiedOn,
                qualityClass = qualityClass,
                qualityMark = qualityMark,
            )
        }
    }
}

/** The form values of an existing batch, so a change of one field leaves the others as they are. */
fun HarvestBatch.toInput() = HarvestBatchInput(
    code = code,
    date = date,
    extractorName = extractorName,
    honeyType = honeyType,
    notes = notes,
    containerId = containerId,
    emptiedOn = emptiedOn,
    qualityClass = qualityClass,
    qualityMark = qualityMark,
)
