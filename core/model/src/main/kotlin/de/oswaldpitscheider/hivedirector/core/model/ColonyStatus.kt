package de.oswaldpitscheider.hivedirector.core.model

/** Status of a [Colony]. Can change between any two values. */
enum class ColonyStatus(override val code: String) : StableCode {
    ACTIVE("ACTIVE"),
    DEAD("DEAD"),
    MERGED("MERGED"),
    SOLD("SOLD"),
    ABSCONDED("ABSCONDED"),
    ;

    companion object {
        fun fromCode(code: String): ColonyStatus? = stableCodeOf<ColonyStatus>(code)
    }
}
