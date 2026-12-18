package de.oswaldpitscheider.hivedirector.core.model.sync

/**
 * The files of attachments on this device, named by [de.oswaldpitscheider.hivedirector.core.model.Attachment.fileKey]
 * (ADR 0069). A file never changes, because its name is the hash of its content.
 */
interface AttachmentFiles {
    /** The keys of the files on the device. */
    suspend fun keys(): Set<String>

    suspend fun read(key: String): ByteArray?

    /** Stores the file, and clears a "damaged" mark of the key (AT-06). */
    suspend fun put(key: String, bytes: ByteArray)

    suspend fun delete(key: String)

    /** The space the files use, in bytes (AT-10). */
    suspend fun totalBytes(): Long

    /** AT-06: a file that was loaded but did not match its hash. */
    suspend fun markDamaged(key: String)

    suspend fun damagedKeys(): Set<String>
}

/** The folder `attachments` next to the sync file in the folder the user chose (AT-04). */
interface AttachmentFolder {
    /** The keys of the files with their time of last change, or null when the folder cannot be reached (SY-06). */
    suspend fun list(uri: String): Map<String, java.time.Instant?>?

    /** SY-33: the keys of the files with their size in bytes, or null when the folder cannot be reached (SY-06). */
    suspend fun sizes(uri: String): Map<String, Long>?

    /** The file, or null when it is not there or cannot be read. */
    suspend fun read(uri: String, key: String): ByteArray?

    /** False when the folder cannot be written. */
    suspend fun write(uri: String, key: String, bytes: ByteArray): Boolean

    suspend fun delete(uri: String, key: String): Boolean
}
