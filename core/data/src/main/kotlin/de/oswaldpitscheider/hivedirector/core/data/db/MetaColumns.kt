package de.oswaldpitscheider.hivedirector.core.data.db

import java.time.Instant
import java.util.UUID

/** Common fields of every synced record plus the device-local [syncedVersion]. Embedded in every entity. */
data class MetaColumns(
    val id: UUID,
    val version: Int,
    val updatedAt: Instant,
    val updatedBy: UUID,
    val deletedAt: Instant?,
    /** The record's version after the last successful sync; null if never synced. Not part of the sync file. */
    val syncedVersion: Int?,
)
