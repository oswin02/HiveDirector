package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** TT-01: the working time of a person on a day. Lives in the file of that person (BU-04). */
data class TimeEntry(
    override val meta: RecordMeta,
    val personId: UUID,
    /** Not in the future. */
    val date: LocalDate,
    /** 1 to [MAX_MINUTES]. */
    val durationMinutes: Int,
    val activity: ActivityType,
    /** Soft reference, not together with [colonyId]. */
    val apiaryId: UUID? = null,
    /** Soft reference, not together with [apiaryId]. */
    val colonyId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val MAX_MINUTES = 1440
    }
}

/** TT-02: the fixed list of activities. */
enum class ActivityType(val code: String) {
    INSPECTION("INSPECTION"),
    TREATMENT("TREATMENT"),
    HARVEST("HARVEST"),
    HONEY_PROCESSING("HONEY_PROCESSING"),
    FEEDING("FEEDING"),
    APIARY_WORK("APIARY_WORK"),
    WORKSHOP("WORKSHOP"),
    ADMINISTRATION("ADMINISTRATION"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): ActivityType? = entries.firstOrNull { it.code == code }
    }
}
