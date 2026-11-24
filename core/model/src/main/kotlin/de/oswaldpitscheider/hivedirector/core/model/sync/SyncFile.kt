package de.oswaldpitscheider.hivedirector.core.model.sync

import java.time.Instant
import java.util.UUID

/** The content of the sync file `hivedirector-bees.json.gz`, see docs/04-architecture/sync-format.md. */
data class SyncFile(
    /** Last writer, for display and debugging only. Null before the first write. */
    val writtenAt: Instant?,
    val writtenBy: UUID?,
    /** Last successful sync per device ID, for the 180-day notice. */
    val devices: Map<UUID, Instant>,
    val items: List<SyncItem>,
    /** Which part of the data the file holds (BU-04). */
    val area: SyncArea = SyncArea.Bees,
    /** SY-22: the year files next to the main file: year to the SHA-256 of the file's text. Only the main file has them. */
    val yearFiles: Map<Int, String> = emptyMap(),
) {
    companion object {
        val EMPTY = SyncFile(writtenAt = null, writtenBy = null, devices = emptyMap(), items = emptyList())
    }
}

/** Reading the sync file either gives its content or says why it must not be used. */
sealed interface SyncDecodeResult {
    data class Ok(val file: SyncFile) : SyncDecodeResult

    /** Broken JSON or not a HiveDirector file (SY-07). [reason] names what is wrong, never content of records (ER-02, ER-03). */
    data class Damaged(val reason: String) : SyncDecodeResult

    /** Written by a newer app version (SY-08). */
    data class TooNew(val formatVersion: Int) : SyncDecodeResult
}
