package de.oswaldpitscheider.hivedirector.core.model

/** How a [Colony] was obtained. */
enum class ColonyOrigin(override val code: String) : StableCode {
    SWARM("SWARM"),
    SPLIT("SPLIT"),
    PURCHASED("PURCHASED"),
    PACKAGE("PACKAGE"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): ColonyOrigin? = stableCodeOf<ColonyOrigin>(code)
    }
}
