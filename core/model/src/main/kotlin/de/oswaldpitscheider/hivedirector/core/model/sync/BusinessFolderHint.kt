package de.oswaldpitscheider.hivedirector.core.model.sync

import java.time.Duration
import java.time.Instant

/** BU-15: the business folder has not synced for a while; the data on the device is the state of [lastSync]. */
data class BusinessFolderHint(val lastSync: Instant) {
    companion object {
        /** After this long without a successful sync of the business folder the start page warns. */
        val STALE_AFTER: Duration = Duration.ofDays(14)

        /** The hint, or null when the folder is not connected, has not synced yet or synced recently. */
        fun of(connected: Boolean, lastSync: Instant?, now: Instant): BusinessFolderHint? =
            if (connected && lastSync != null && lastSync.isBefore(now.minus(STALE_AFTER))) BusinessFolderHint(lastSync) else null
    }
}
