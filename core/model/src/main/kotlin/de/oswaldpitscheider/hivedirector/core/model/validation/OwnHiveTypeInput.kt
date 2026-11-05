package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta

/** Raw form value of an [OwnHiveType] (HT-04). Uniqueness of the name is checked by the repository. */
data class OwnHiveTypeInput(val name: String? = null, val colour: LabelColour = LabelColour.TEAL) {
    fun toEntity(meta: RecordMeta): Validated<OwnHiveType> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@OwnHiveTypeInput.name)?.length ?: 0) <= OwnHiveType.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        thenBuild { OwnHiveType(meta = meta, name = name.value, colour = colour) }
    }
}
