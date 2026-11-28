package de.oswaldpitscheider.hivedirector.core.model.weather

/** A station taken out of the choice, with the place it had, for "Undo" (GD-08). */
data class RemovedStation(val index: Int, val station: ChosenStation)

/** The choice after a removal. */
data class Removal(val chosen: List<ChosenStation>, val removed: RemovedStation)

/** GD-08: the rules of the choice, shared by the screens that change it. Null means that nothing changes. */
object ChosenStations {
    /** Adds [station] at the end, never twice and never beyond [ChosenStation.MAX]. */
    fun add(chosen: List<ChosenStation>, station: ChosenStation): List<ChosenStation>? =
        if (chosen.size >= ChosenStation.MAX || chosen.any { it.code == station.code }) null else chosen + station

    fun remove(chosen: List<ChosenStation>, code: String): Removal? {
        val index = chosen.indexOfFirst { it.code == code }
        if (index < 0) return null
        return Removal(chosen.filterNot { it.code == code }, RemovedStation(index, chosen[index]))
    }

    /** "Undo": puts the station back at its place. */
    fun restore(chosen: List<ChosenStation>, removed: RemovedStation): List<ChosenStation>? {
        if (add(chosen, removed.station) == null) return null
        return chosen.toMutableList().apply { add(removed.index.coerceAtMost(size), removed.station) }
    }
}
