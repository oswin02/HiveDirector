package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage

/** Raw form values of a [ContainerType] (HV-28). Uniqueness of the name is checked by the repository. */
data class ContainerTypeInput(
    val name: String? = null,
    /** Empty takes the suggestion from the name (HT-14). */
    val prefix: String? = null,
    val labelWidthMm: String? = null,
    val labelHeightMm: String? = null,
    /** HT-13, QR-14: margin and gap of the settings, for the check that a label fits on A4. */
    val labelPage: LabelPage = LabelPage.DEFAULT,
) {
    fun toEntity(meta: RecordMeta): Validated<ContainerType> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@ContainerTypeInput.name)?.length ?: 0) <= ContainerType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val prefix = optionalPrefix(prefix)
        val size = optionalLabelSize(labelWidthMm, labelHeightMm, labelPage)
        thenBuild { ContainerType(meta, name.value, prefix ?: HiveTypePrefixes.suggest(name.value), size?.value) }
    }
}
