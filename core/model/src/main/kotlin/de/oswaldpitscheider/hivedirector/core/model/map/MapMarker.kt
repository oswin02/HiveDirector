package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint

/** Something a map shows at one place and may merge with others close by (AM-05). */
interface MapMarker {
    val position: GeoPoint

    /** The marker carries a sign: something to do at an apiary (AM-05), or a chosen station (AM-14). */
    val flagged: Boolean
}
