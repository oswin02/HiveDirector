package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles

/** The attachment files of one device, in memory. */
class FakeAttachmentFiles : AttachmentFiles {
    val files = linkedMapOf<String, ByteArray>()
    val damaged = linkedSetOf<String>()

    override suspend fun keys(): Set<String> = files.keys.toSet()

    override suspend fun read(key: String): ByteArray? = files[key]

    override suspend fun put(key: String, bytes: ByteArray) {
        files[key] = bytes
        damaged.remove(key)
    }

    override suspend fun delete(key: String) {
        files.remove(key)
        damaged.remove(key)
    }

    override suspend fun totalBytes(): Long = files.values.sumOf { it.size.toLong() }

    override suspend fun markDamaged(key: String) {
        damaged += key
    }

    override suspend fun damagedKeys(): Set<String> = damaged.toSet()
}
