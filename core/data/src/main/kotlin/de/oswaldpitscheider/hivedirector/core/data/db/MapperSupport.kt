package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalTime

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.
// Helpers that the mappers of every area use.

internal fun RecordMeta.toColumns(syncedVersion: Int?) =
    MetaColumns(id, version, updatedAt, updatedBy, deletedAt, syncedVersion)

internal fun MetaColumns.toDomain() = RecordMeta(id, version, updatedAt, updatedBy, deletedAt)

/** Codes in the database are written by this app, so an unknown one is a programming error. */
internal fun <T> decode(code: String, kind: String, fromCode: (String) -> T?): T =
    checkNotNull(fromCode(code)) { "Unknown $kind code in the database: '$code'" }

/** HT-13: both sides or no size. */
internal fun labelSize(width: Int?, height: Int?): LabelSize? = if (width != null && height != null) LabelSize(width, height) else null

internal fun parts(text: String): List<String> = text.split(';').filter { it.isNotEmpty() }

/** `head@HH:mm-HH:mm` as the head and the two times. */
internal fun timed(part: String): Triple<String, LocalTime, LocalTime> {
    val (head, times) = part.split('@', limit = 2)
    val (from, to) = times.split('-', limit = 2)
    return Triple(head, LocalTime.parse(from), LocalTime.parse(to))
}
