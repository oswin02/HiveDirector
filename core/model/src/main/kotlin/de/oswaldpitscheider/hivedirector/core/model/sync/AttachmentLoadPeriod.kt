package de.oswaldpitscheider.hivedirector.core.model.sync

import java.time.Instant
import java.time.ZoneId

/** AT-13, ADR 0096: how far back a sync loads the files of attachments by itself; older ones load on a tap (AT-14). */
enum class AttachmentLoadPeriod(val code: String) {
    THIS_AND_LAST_SEASON("THIS_AND_LAST_SEASON"),
    LAST_3_YEARS("LAST_3_YEARS"),
    ALL("ALL"),
    ;

    /** Attachments changed before this time wait for a tap; null loads all. */
    fun since(now: Instant, zone: ZoneId): Instant? {
        val back = when (this) {
            THIS_AND_LAST_SEASON -> 1L
            LAST_3_YEARS -> 2L
            ALL -> return null
        }
        return now.atZone(zone).toLocalDate().withDayOfYear(1).minusYears(back).atStartOfDay(zone).toInstant()
    }

    companion object {
        val DEFAULT = THIS_AND_LAST_SEASON

        fun fromCode(code: String?): AttachmentLoadPeriod = entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}
