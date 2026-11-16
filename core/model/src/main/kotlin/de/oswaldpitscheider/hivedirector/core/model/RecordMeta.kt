package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * Common fields of every synced record, see docs/03-domain/data-model.md ("Common Fields").
 * Every change goes through [touch] or [delete], so the version always increases by one.
 */
data class RecordMeta(
    val id: UUID,
    val version: Int,
    val updatedAt: Instant,
    val updatedBy: UUID,
    val deletedAt: Instant?,
) {
    init {
        require(version >= 1) { "version must be at least 1, was $version" }
    }

    /** A record with [deletedAt] set is a tombstone. */
    val isDeleted: Boolean get() = deletedAt != null

    fun touch(at: Instant, by: UUID): RecordMeta {
        check(!isDeleted) { "Tombstone $id cannot be changed" }
        return copy(version = version + 1, updatedAt = at.toMillis(), updatedBy = by)
    }

    /** Pass the same [at] to every record of one cascade, so the cascade can be recognised later. */
    fun delete(at: Instant, by: UUID): RecordMeta {
        check(!isDeleted) { "Tombstone $id is already deleted" }
        val millis = at.toMillis()
        return copy(version = version + 1, updatedAt = millis, updatedBy = by, deletedAt = millis)
    }

    companion object {
        /** Placeholder for validating a form before the record exists; never saved. */
        val FORM_CHECK: RecordMeta = create(UUID(0, 0), Instant.EPOCH, UUID(0, 0))

        fun create(id: UUID, at: Instant, by: UUID): RecordMeta =
            RecordMeta(id = id, version = 1, updatedAt = at.toMillis(), updatedBy = by, deletedAt = null)

        /** The sync file stores instants with millisecond precision. */
        private fun Instant.toMillis(): Instant = truncatedTo(ChronoUnit.MILLIS)
    }
}
