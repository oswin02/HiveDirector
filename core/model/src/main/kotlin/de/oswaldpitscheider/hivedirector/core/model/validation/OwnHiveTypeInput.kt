package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta

/** Raw form value of an [OwnHiveType] (HT-04). Uniqueness of the name is checked by the repository. */
data class OwnHiveTypeInput(
    val name: String? = null,
    val colour: LabelColour = LabelColour.TEAL,
    val removalAllowed: Boolean = true,
    /** HV-20: the weight of a full honey comb in kg; empty for none. */
    val combWeightKg: String? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<OwnHiveType> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@OwnHiveTypeInput.name)?.length ?: 0) <= OwnHiveType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val weight = optionalCombWeight(combWeightKg)
        thenBuild { OwnHiveType(meta = meta, name = name.value, colour = colour, removalAllowed = removalAllowed, combWeight = weight?.value) }
    }
}
