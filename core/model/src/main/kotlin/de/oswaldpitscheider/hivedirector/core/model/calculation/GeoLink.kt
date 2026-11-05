package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.math.BigDecimal
import java.net.URLEncoder

/** The standard geo link that makes Android open the map app of the beekeeper's choice (AL-10). */
object GeoLink {
    /** `geo:latitude,longitude?q=latitude,longitude(name)`: the name labels the marker. */
    fun of(latitude: Double, longitude: Double, name: String): String {
        val position = "${plain(latitude)},${plain(longitude)}"
        // URLEncoder writes a space as "+"; in a link it is "%20".
        val label = URLEncoder.encode(name, Charsets.UTF_8).replace("+", "%20")
        return "geo:$position?q=$position($label)"
    }

    private fun plain(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
