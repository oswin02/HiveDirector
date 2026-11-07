package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType

/** HT-14, ADR 0062: the prefix of a type for labels printed in advance (QR-53). */
object HiveTypePrefixes {
    const val MAX_LENGTH = 10

    private fun default(type: HiveType): String = when (type) {
        HiveType.DADANT -> "DA-"
        HiveType.ZANDER -> "ZA-"
        HiveType.DEUTSCH_NORMALMASS -> "DN-"
        HiveType.LANGSTROTH -> "LA-"
        HiveType.NUCLEUS_BOX -> "AB-"
        HiveType.MATING_NUC -> "BK-"
    }

    /** The changed prefix of the setting, else the default of the type. */
    fun of(type: HiveType, setting: HiveTypeSetting?): String = setting?.prefix ?: default(type)

    fun of(type: OwnHiveType): String = type.prefix.ifEmpty { suggest(type.name) }

    /** HT-14, HV-28: the first two characters of a new type's name in capitals and `-`. */
    fun suggest(name: String): String = name.trim().take(2).uppercase() + "-"
}
