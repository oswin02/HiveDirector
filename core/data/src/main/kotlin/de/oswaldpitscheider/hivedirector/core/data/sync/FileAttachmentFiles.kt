package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The attachment files in a folder of the app's own storage (AT-01). A damaged file is marked by an empty file beside the name (AT-06). */
class FileAttachmentFiles(private val dir: File) : AttachmentFiles {

    override suspend fun keys(): Set<String> = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().filter { it.isFile && !it.name.endsWith(DAMAGED) && !it.name.endsWith(TEMP) }.map { it.name }.toSet()
    }

    override suspend fun read(key: String): ByteArray? = withContext(Dispatchers.IO) {
        file(key)?.takeIf { it.isFile }?.readBytes()
    }

    override suspend fun put(key: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val target = file(key) ?: return@withContext
        dir.mkdirs()
        // Written beside the name first, so a file that is read is never half written.
        val temp = File(dir, key + TEMP)
        temp.writeBytes(bytes)
        if (!temp.renameTo(target)) {
            temp.delete()
            error("Could not store attachment file")
        }
        File(dir, key + DAMAGED).delete()
        Unit
    }

    override suspend fun delete(key: String) = withContext(Dispatchers.IO) {
        file(key)?.delete()
        File(dir, key + DAMAGED).delete()
        Unit
    }

    override suspend fun totalBytes(): Long = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().filter { it.isFile && !it.name.endsWith(DAMAGED) && !it.name.endsWith(TEMP) }.sumOf { it.length() }
    }

    override suspend fun markDamaged(key: String) = withContext(Dispatchers.IO) {
        if (file(key) == null) return@withContext
        dir.mkdirs()
        File(dir, key + DAMAGED).createNewFile()
        Unit
    }

    override suspend fun damagedKeys(): Set<String> = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().map { it.name }.filter { it.endsWith(DAMAGED) }.map { it.removeSuffix(DAMAGED) }.toSet()
    }

    /** The file of a key, or null for a key that is not a plain file name. */
    private fun file(key: String): File? =
        key.takeIf { it.isNotEmpty() && !it.startsWith(".") && it.all { c -> c.isLetterOrDigit() || c == '.' || c == '-' || c == '_' } && ".." !in it }
            ?.let { File(dir, it) }

    private companion object {
        const val DAMAGED = ".damaged"
        const val TEMP = ".part"
    }
}
