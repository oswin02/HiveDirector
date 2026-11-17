package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod

/** MO-09: writes the ZIP of the bookings of a period into the app's cache. */
interface BookingExporter {
    /** The address of the finished file, or null when it could not be written. */
    suspend fun export(period: ExportPeriod): String?
}
