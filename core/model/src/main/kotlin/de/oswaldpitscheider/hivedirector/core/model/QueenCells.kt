package de.oswaldpitscheider.hivedirector.core.model

/** Queen cells found during an [Inspection]. */
enum class QueenCells(override val code: String) : StableCode {
    NONE("NONE"),
    PLAY_CUPS("PLAY_CUPS"),
    SWARM("SWARM"),
    SUPERSEDURE("SUPERSEDURE"),
    EMERGENCY("EMERGENCY"),
    ;

    companion object {
        fun fromCode(code: String): QueenCells? = stableCodeOf<QueenCells>(code)
    }
}
