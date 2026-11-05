package de.oswaldpitscheider.hivedirector.core.model

/** HT-02: the predefined hive types, in the order they are offered (ADR 0042). Own types are [OwnHiveType]. */
enum class HiveType(override val code: String) : StableCode {
    DADANT("DADANT"),
    ZANDER("ZANDER"),
    DEUTSCH_NORMALMASS("DEUTSCH_NORMALMASS"),
    LANGSTROTH("LANGSTROTH"),
    NUCLEUS_BOX("NUCLEUS_BOX"),
    MATING_NUC("MATING_NUC"),
    ;

    companion object {
        fun fromCode(code: String): HiveType? = stableCodeOf<HiveType>(code)
    }
}
