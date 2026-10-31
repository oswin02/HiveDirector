package de.oswaldpitscheider.hivedirector.core.model

import java.time.ZoneId

/** The device's current time zone. Asked on every use, because "today" follows the zone the device is in now. */
fun interface TimeZoneProvider {
    fun zone(): ZoneId
}
