package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFolder
import java.time.Instant

/** The folder `attachments` in memory, shared by several devices like a cloud folder. */
class FakeAttachmentFolder : AttachmentFolder {
    val files = linkedMapOf<String, ByteArray>()
    val changed = linkedMapOf<String, Instant?>()

    /** True when the folder permission is gone (SY-06). */
    var lost = false

    /** Keys whose content cannot be read yet, like a file a cloud provider has not delivered. */
    val notDelivered = mutableSetOf<String>()

    /** Set while the folder cannot be written. */
    var readOnly = false

    var now: Instant = Instant.parse("2026-11-12T10:00:00Z")

    override suspend fun list(uri: String): Map<String, Instant?>? = if (lost) null else files.keys.associateWith { changed[it] }

    override suspend fun sizes(uri: String): Map<String, Long>? = if (lost) null else files.mapValues { it.value.size.toLong() }

    override suspend fun read(uri: String, key: String): ByteArray? = if (lost || key in notDelivered) null else files[key]

    override suspend fun write(uri: String, key: String, bytes: ByteArray): Boolean {
        if (lost || readOnly) return false
        files[key] = bytes
        changed[key] = now
        return true
    }

    override suspend fun delete(uri: String, key: String): Boolean {
        if (lost || readOnly) return false
        files.remove(key)
        changed.remove(key)
        return true
    }
}
