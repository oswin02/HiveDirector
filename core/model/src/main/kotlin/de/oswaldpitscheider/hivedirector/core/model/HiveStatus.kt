package de.oswaldpitscheider.hivedirector.core.model

/** Status of a [Hive]. */
enum class HiveStatus(override val code: String) : StableCode {
    ACTIVE("ACTIVE"),
    RETIRED("RETIRED"),
    ;

    companion object {
        fun fromCode(code: String): HiveStatus? = stableCodeOf<HiveStatus>(code)
    }
}
