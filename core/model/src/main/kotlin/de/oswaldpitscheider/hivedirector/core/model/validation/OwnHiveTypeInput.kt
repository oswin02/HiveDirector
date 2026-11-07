package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage

/** Raw form value of an [OwnHiveType] (HT-04). Uniqueness of the name is checked by the repository. */
data class OwnHiveTypeInput(
    val name: String? = null,
    val colour: LabelColour = LabelColour.TEAL,
    val removalAllowed: Boolean = true,
    /** HV-20: the weight of a full honey comb in kg; empty for none. */
    val combWeightKg: String? = null,
    /** HT-14: empty takes the suggestion from the name. */
    val prefix: String? = null,
    /** HT-13: the label size in mm, both or none. */
    val labelWidthMm: String? = null,
    val labelHeightMm: String? = null,
    /** HT-13, QR-14: margin and gap of the settings, for the check that a label fits on A4. */
    val labelPage: LabelPage = LabelPage.DEFAULT,
) {
    fun toEntity(meta: RecordMeta): Validated<OwnHiveType> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@OwnHiveTypeInput.name)?.length ?: 0) <= OwnHiveType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val weight = optionalCombWeight(combWeightKg)
        val prefix = optionalPrefix(prefix)
        val size = optionalLabelSize(labelWidthMm, labelHeightMm, labelPage)
        thenBuild {
            OwnHiveType(
                meta = meta, name = name.value, colour = colour, removalAllowed = removalAllowed, combWeight = weight?.value,
                prefix = prefix ?: HiveTypePrefixes.suggest(name.value), labelSize = size?.value,
            )
        }
    }
}
