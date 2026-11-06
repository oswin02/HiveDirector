package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [HarvestRemoval] (HV-13): full combs or an amount in kg, the kg winning when both are given. */
data class HarvestRemovalInput(
    val colonyId: UUID,
    val date: LocalDate,
    val combs: String = "",
    val amountKg: String = "",
    val honeyType: String? = null,
    val personId: UUID? = null,
) {
    /** [combWeight] is the weight of a full honey comb of the colony's hive type (HV-17), null when none is set. */
    fun toEntity(meta: RecordMeta, today: LocalDate, combWeight: Grams?): Validated<HarvestRemoval> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val combCount = parseWholeNumber(combs)
        val kg = amountKg.trim()
        val entered = if (kg.isEmpty()) null else accept(parseKilograms(kg))
        val count = (combCount as? Validated.Valid)?.value
        if (combCount is Validated.Invalid) accept(combCount) // reports the format error
        check(count == null || count in HarvestRemoval.COMBS, ValidationError.COMBS_OUT_OF_RANGE)
        check(entered != null || count != null || combCount is Validated.Invalid, ValidationError.REMOVAL_AMOUNT_MISSING)
        thenBuild {
            val amount = entered?.value ?: count?.let { c -> combWeight?.let { Grams(c * it.value) } }
            HarvestRemoval(
                meta = meta, colonyId = colonyId, date = date, combs = count, amount = amount, amountEntered = entered != null,
                honeyType = normalizeText(honeyType), personId = personId,
            )
        }
    }
}
