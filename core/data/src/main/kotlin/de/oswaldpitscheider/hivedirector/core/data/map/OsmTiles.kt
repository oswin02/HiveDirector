package de.oswaldpitscheider.hivedirector.core.data.map

/** The tile server of the map and how the app asks it (AM-07 to AM-09, ADR 0104). */
object OsmTiles {
    /** The one place that names the tile server. */
    const val TILE_URL = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    const val REFERER = "https://hivedirector.app"
    const val MAX_CACHE_BYTES = 100L * 1024 * 1024

    fun userAgent(version: String) = "HiveDirector/$version (+$REFERER)"
}
