package de.oswaldpitscheider.hivedirector.core.model.calculation

/** A position in decimal degrees (HM-04). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** Reads a position from text another app put on the clipboard or shared (AL-04, AL-05). Opens no connection. */
object PositionText {
    private const val DEGREES = """(-?\d+(?:\.\d+)?)"""
    private val NUMBER = Regex("""-?\d+(?:[.,]\d+)?""")

    // AL-05: the pin of a Google Maps place is more exact than the centre of the map shown after "@".
    private val googlePin = Regex("""!3d$DEGREES!4d$DEGREES""")
    private val query = Regex("""[?&](?:query|q)=$DEGREES(?:,|%2C)$DEGREES""", RegexOption.IGNORE_CASE)
    private val geoPath = Regex("""geo:$DEGREES,$DEGREES""", RegexOption.IGNORE_CASE)
    private val osmMarker = Regex("""[?&]mlat=$DEGREES&(?:amp;)?mlon=$DEGREES""")
    private val osmMap = Regex("""#map=\d+/$DEGREES/$DEGREES""")
    private val googleCentre = Regex("""@$DEGREES,$DEGREES""")

    /** AL-04: the whole text is one pair of coordinates, latitude first. */
    fun pasted(text: String): GeoPoint? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return when {
            ';' in trimmed -> pair(trimmed.split(';'), commaDecimals = true)
            '\n' in trimmed -> pair(trimmed.lines().filter { it.isNotBlank() }, commaDecimals = true)
            // A single comma separates the pair, so the numbers use points.
            trimmed.count { it == ',' } == 1 -> pair(trimmed.split(','), commaDecimals = false)
            else -> pair(trimmed.split(Regex("""\s+""")), commaDecimals = true)
        }
    }

    /** AL-05: a `geo:` link, an OpenStreetMap link, a Google Maps address with coordinates, or coordinates as in [pasted]. */
    fun shared(text: String): GeoPoint? =
        first(googlePin, text)
            ?: first(query, text)
            ?: geo(text)
            ?: first(osmMarker, text)
            ?: first(osmMap, text)
            ?: first(googleCentre, text)
            ?: pasted(text)

    /** A `geo:` link holds the position in its path; "geo:0,0?q=…" holds it in the query, found above. */
    private fun geo(text: String): GeoPoint? = first(geoPath, text)

    private fun first(regex: Regex, text: String): GeoPoint? =
        regex.findAll(text).firstNotNullOfOrNull { match ->
            point(match.groupValues[1].toDoubleOrNull(), match.groupValues[2].toDoubleOrNull())
        }

    private fun pair(parts: List<String>, commaDecimals: Boolean): GeoPoint? {
        if (parts.size != 2) return null
        return point(number(parts[0], commaDecimals), number(parts[1], commaDecimals))
    }

    private fun number(token: String, commaDecimals: Boolean): Double? {
        val trimmed = token.trim()
        if (!NUMBER.matches(trimmed) || (',' in trimmed && !commaDecimals)) return null
        return trimmed.replace(',', '.').toDoubleOrNull()
    }

    /** HM-04: latitude −90 to 90, longitude −180 to 180. */
    private fun point(latitude: Double?, longitude: Double?): GeoPoint? =
        if (latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) GeoPoint(latitude, longitude) else null
}
