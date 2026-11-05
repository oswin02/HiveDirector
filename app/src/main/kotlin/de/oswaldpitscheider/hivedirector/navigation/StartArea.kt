package de.oswaldpitscheider.hivedirector.navigation

/** LO-16: the area the app opens on. */
object StartArea {
    /** Up to this many apiaries, a first start opens the colonies. */
    const val FEW_APIARIES = 3

    /** [lastUsed] is the name of the area used last, null at the first start. */
    fun of(lastUsed: String?, apiaryCount: Int): TopLevelDestination =
        TopLevelDestination.entries.firstOrNull { it.name == lastUsed }
            ?: if (apiaryCount <= FEW_APIARIES) TopLevelDestination.COLONIES else TopLevelDestination.APIARIES
}
