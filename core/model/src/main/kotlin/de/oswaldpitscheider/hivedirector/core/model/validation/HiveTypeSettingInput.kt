package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta

/** Raw form values of a [HiveTypeSetting] (HT-11); a null value keeps the default of the type. */
data class HiveTypeSettingInput(
    val code: HiveType,
    val name: String? = null,
    val colour: LabelColour? = null,
    val removalAllowed: Boolean? = null,
    /** HV-20: the weight of a full honey comb in kg; empty for none. */
    val combWeightKg: String? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<HiveTypeSetting> = validate {
        val name = normalizeText(name)
        check((name?.length ?: 0) <= OwnHiveType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val weight = optionalCombWeight(combWeightKg)
        thenBuild { HiveTypeSetting(meta, code, name, colour, removalAllowed, weight?.value) }
    }
}
