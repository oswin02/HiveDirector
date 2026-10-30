package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.util.UUID

/** Raw form values of a [HarvestEntry]; the amount is typed in kg (HV-04). */
data class HarvestEntryInput(
    val batchId: UUID,
    val colonyId: UUID? = null,
    val amountKg: String = "",
) {
    fun toEntity(meta: RecordMeta): Validated<HarvestEntry> = when (val amount = parseKilograms(amountKg)) {
        is Validated.Invalid -> amount
        is Validated.Valid -> Validated.Valid(HarvestEntry(meta = meta, batchId = batchId, colonyId = colonyId, amount = amount.value))
    }
}
