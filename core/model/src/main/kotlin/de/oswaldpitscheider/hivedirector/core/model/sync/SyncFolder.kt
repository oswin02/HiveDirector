package de.oswaldpitscheider.hivedirector.core.model.sync

/** The sync file in the folder the user chose (SAF on Android, a fake in tests). */
interface SyncFolder {
    /** Reads the sync file of [area] from the folder [uri], unpacked (LO-03, BU-04). */
    suspend fun read(uri: String, area: SyncArea = SyncArea.Bees): FolderRead

    /** Writes the file, packed with gzip; false when the folder can no longer be reached (SY-06). */
    suspend fun write(uri: String, text: String, area: SyncArea = SyncArea.Bees): Boolean

    /** Whether the file of [area] is in the folder (SY-23); null when the folder can no longer be reached (SY-06). */
    suspend fun exists(uri: String, area: SyncArea): Boolean?

    /** The folder's name for the sync screen, or null when it cannot be reached. */
    suspend fun displayName(uri: String): String?
}

sealed interface FolderRead {
    /** No sync file yet: the first sync creates it. */
    data object Missing : FolderRead

    data class Content(val text: String) : FolderRead

    /** The permission is gone or the folder was moved (SY-06). */
    data object Lost : FolderRead
}
