package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage

/** Raw form values of a [HiveTypeSetting] (HT-11); a null value keeps the default of the type. */
data class HiveTypeSettingInput(
    val code: HiveType,
    val name: String? = null,
    val colour: LabelColour? = null,
    val removalAllowed: Boolean? = null,
    /** HV-20: the weight of a full honey comb in kg; empty for none. */
    val combWeightKg: String? = null,
    /** HT-14: empty keeps the default prefix of the type. */
    val prefix: String? = null,
    /** HT-13: the label size in mm, both or none. */
    val labelWidthMm: String? = null,
    val labelHeightMm: String? = null,
    /** HT-13, QR-14: margin and gap of the settings, for the check that a label fits on A4. */
    val labelPage: LabelPage = LabelPage.DEFAULT,
) {
    fun toEntity(meta: RecordMeta): Validated<HiveTypeSetting> = validate {
        val name = normalizeText(name)
        check((name?.length ?: 0) <= OwnHiveType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val weight = optionalCombWeight(combWeightKg)
        val prefix = optionalPrefix(prefix)
        val size = optionalLabelSize(labelWidthMm, labelHeightMm, labelPage)
        thenBuild { HiveTypeSetting(meta, code, name, colour, removalAllowed, weight?.value, prefix, size?.value) }
    }
}
