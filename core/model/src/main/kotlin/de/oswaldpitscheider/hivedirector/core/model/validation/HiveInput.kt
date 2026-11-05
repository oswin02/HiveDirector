package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.util.UUID

/** Raw form values of a [Hive]. Uniqueness of the number (HM-12) is checked by the repository. */
data class HiveInput(
    val number: String = "",
    val name: String? = null,
    val apiaryId: UUID? = null,
    val status: HiveStatus = HiveStatus.ACTIVE,
    val notes: String? = null,
    /** HT-01: a predefined type, or [ownTypeId], or neither. */
    val type: HiveType? = null,
    val ownTypeId: UUID? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<Hive> = validate {
        val number = number.trim() // HM-17
        check(number.isNotEmpty(), ValidationError.HIVE_NUMBER_MISSING)
        check(number.length <= HiveNumber.MAX_LENGTH, ValidationError.HIVE_NUMBER_TOO_LONG)
        check(HiveNumber.FORBIDDEN_CHAR !in number, ValidationError.HIVE_NUMBER_CONTAINS_PIPE) // HM-11
        check(type == null || ownTypeId == null, ValidationError.HIVE_TWO_TYPES) // HT-01
        thenBuild {
            Hive(
                meta = meta,
                number = HiveNumber(number),
                name = normalizeText(name),
                apiaryId = apiaryId,
                status = status,
                notes = normalizeText(notes),
                type = type,
                ownTypeId = ownTypeId,
            )
        }
    }
}
