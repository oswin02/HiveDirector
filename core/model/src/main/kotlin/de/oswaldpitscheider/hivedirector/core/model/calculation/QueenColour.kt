package de.oswaldpitscheider.hivedirector.core.model.calculation

/** International queen marking colour (HM-23). Calculated from the queen year, never stored. */
enum class QueenColour {
    WHITE,
    YELLOW,
    RED,
    GREEN,
    BLUE,
    ;

    companion object {
        /** Years ending in 1/6 white, 2/7 yellow, 3/8 red, 4/9 green, 5/0 blue; null without a year. */
        fun forYear(year: Int?): QueenColour? = year?.let { entries[Math.floorMod(it - 1, entries.size)] }
    }
}
