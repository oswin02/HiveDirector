package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Treatment]. [withdrawalDays] starts empty and is never pre-filled (RM-11). */
data class TreatmentInput(
    val colonyId: UUID,
    val date: LocalDate,
    val endDate: LocalDate? = null,
    val product: String? = null,
    val dose: String? = null,
    val withdrawalDays: Int? = null,
    val notes: String? = null,
    val personId: UUID? = null,
    val purchaseId: UUID? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<Treatment> = validate {
        val product = required(normalizeText(product), ValidationError.PRODUCT_MISSING)
        check(withdrawalDays == null || withdrawalDays >= 0, ValidationError.WITHDRAWAL_DAYS_NEGATIVE) // RM-11
        val withdrawalDays = required(withdrawalDays, ValidationError.WITHDRAWAL_DAYS_MISSING) // RM-11
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE) // RM-14
        check(endDate == null || !endDate.isBefore(date), ValidationError.END_BEFORE_START) // RM-15
        thenBuild {
            Treatment(
                meta = meta,
                colonyId = colonyId,
                date = date,
                endDate = endDate,
                product = product.value,
                dose = normalizeText(dose),
                withdrawalDays = withdrawalDays.value,
                notes = normalizeText(notes),
                personId = personId,
                purchaseId = purchaseId,
            )
        }
    }
}
