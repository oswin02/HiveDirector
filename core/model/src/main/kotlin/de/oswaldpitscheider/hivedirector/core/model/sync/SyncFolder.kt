package de.oswaldpitscheider.hivedirector.core.model.sync

/** The sync file in the folder the user chose (SAF on Android, a fake in tests). */
interface SyncFolder {
    /** Reads the sync file of [area] from the folder [uri], unpacked (LO-03, BU-04). */
    suspend fun read(uri: String, area: SyncArea = SyncArea.Bees): FolderRead

    /** Writes the file, packed with gzip; false when the folder can no longer be reached (SY-06). */
    suspend fun write(uri: String, text: String, area: SyncArea = SyncArea.Bees): Boolean

    /** Whether the file of [area] is in the folder (SY-23); null when the folder can no longer be reached (SY-06). */
    suspend fun exists(uri: String, area: SyncArea): Boolean?

    /**
     * SY-39: the stamp of the file of [area], its size and time of the last change, which changes whenever its content does;
     * null when the file is missing, the folder cannot be reached or the folder's app tells neither.
     */
    suspend fun stamp(uri: String, area: SyncArea): String?

    /**
     * SY-26: the conflict copies of the beekeeping file in the folder, sorted by name; null when the folder can no
     * longer be reached (SY-06).
     */
    suspend fun conflictCopies(uri: String): List<ConflictCopy>?

    /** SY-26: the conflict copy [name] from [conflictCopies], unpacked. Never written or deleted by the app. */
    suspend fun readCopy(uri: String, name: String): FolderRead

    /**
     * SY-27: deletes the conflict copy [name] from the folder, only on the user's request. True when it is gone (also when it
     * was not there any more), false when it could not be deleted, null when the folder can no longer be reached (SY-06).
     */
    suspend fun deleteCopy(uri: String, name: String): Boolean?

    /** The folder's name for the sync screen, or null when it cannot be reached. */
    suspend fun displayName(uri: String): String?
}

/**
 * A conflict copy of the cloud app next to the beekeeping file. [stamp] changes whenever the file's content does
 * (size and time of the last change), so a copy already merged need not be read again.
 */
data class ConflictCopy(val name: String, val stamp: String)

sealed interface FolderRead {
    /** No sync file yet: the first sync creates it. */
    data object Missing : FolderRead

    data class Content(val text: String) : FolderRead

    /** The permission is gone or the folder was moved (SY-06). */
    data object Lost : FolderRead

    /** SY-37: the file is too large to be a sync file, packed or unpacked; it counts as damaged (SY-07). */
    data object TooLarge : FolderRead
}
