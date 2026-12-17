package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import androidx.core.net.toUri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFolder
import de.oswaldpitscheider.hivedirector.core.model.sync.ConflictCopies
import de.oswaldpitscheider.hivedirector.core.model.sync.ConflictCopy
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCompression
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import javax.inject.Inject

/**
 * The sync file in a folder chosen through the system dialog (SAF, ADR 0002). Any provider works:
 * Google Drive, Nextcloud, OneDrive or local storage (SY-03). A folder that cannot be reached any more is "lost" (SY-06).
 */
class SafSyncFolder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: ErrorLog,
) : SyncFolder, AttachmentFolder {

    override suspend fun read(uri: String, area: SyncArea): FolderRead = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext FolderRead.Lost
        val file = try {
            folder.findFile(area.fileName)
        } catch (e: Exception) {
            return@withContext lost(e, FolderRead.Lost)
        } ?: return@withContext FolderRead.Missing
        readText(file)
    }

    /** A file is never read whole when it is larger than a sync file can be (SY-37). */
    private fun readText(file: DocumentFile): FolderRead = try {
        context.contentResolver.openInputStream(file.uri)?.use { input ->
            val bytes = SyncFileCompression.readAtMost(input, SyncFileCompression.MAX_PACKED_BYTES) ?: return@use FolderRead.TooLarge
            // A file that is not gzip goes on as text, so the codec reports it as damaged (SY-07).
            SyncFileCompression.unpack(bytes)?.let { FolderRead.Content(it) } ?: FolderRead.TooLarge
        } ?: FolderRead.Lost
    } catch (e: Exception) {
        // SY-32: whatever the provider throws ends here, as a folder that cannot be read.
        lost(e, FolderRead.Lost)
    }

    override suspend fun write(uri: String, text: String, area: SyncArea): Boolean = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext false
        replace(folder, area.fileName, MIME_TYPE, SyncFileCompression.compress(text))
    }

    /**
     * SY-33, ADR 0126: writes [bytes] as `<name>.tmp` and renames it to [name] once complete, so an interrupted write never
     * leaves a half file under the real name. A folder app that cannot rename gets the file written in place.
     */
    private fun replace(dir: DocumentFile, name: String, mime: String, bytes: ByteArray): Boolean {
        val tempName = name + TEMP_SUFFIX
        var temp: DocumentFile? = null
        return try {
            dir.findFile(tempName)?.delete()
            temp = dir.createFile(TEMP_MIME, tempName)
            if (temp == null || temp.name != tempName || !canRename(temp)) {
                temp?.delete()
                temp = null
                return writeInPlace(dir, name, mime, bytes)
            }
            if (!writeTo(temp, bytes)) return false
            dir.findFile(name)?.let { old -> if (!old.delete()) return false }
            // The old file is gone now; a rename that fails all the same writes the file in place.
            if (!temp.renameTo(name)) return writeInPlace(dir, name, mime, bytes)
            temp = null
            true
        } catch (e: Exception) {
            lost(e, false)
        } finally {
            // A temporary file that did not become the file is not left behind.
            temp?.let { runCatching { it.delete() }.onFailure { e -> log.error(ErrorArea.SYNC_FOLDER, e) } }
        }
    }

    private fun writeInPlace(dir: DocumentFile, name: String, mime: String, bytes: ByteArray): Boolean {
        val file = dir.findFile(name) ?: dir.createFile(mime, name) ?: return false
        // "wt" truncates, so a shorter file leaves nothing of the old one behind.
        return writeTo(file, bytes)
    }

    private fun writeTo(file: DocumentFile, bytes: ByteArray): Boolean =
        context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(bytes); true } ?: false

    /** Whether the folder's app renames [file] (FLAG_SUPPORTS_RENAME). */
    private fun canRename(file: DocumentFile): Boolean =
        context.contentResolver.query(file.uri, arrayOf(DocumentsContract.Document.COLUMN_FLAGS), null, null, null)?.use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) and DocumentsContract.Document.FLAG_SUPPORTS_RENAME != 0
        } ?: false

    override suspend fun exists(uri: String, area: SyncArea): Boolean? = withContext(Dispatchers.IO) {
        folder(uri)?.let { it.findFile(area.fileName) != null }
    }

    override suspend fun stamp(uri: String, area: SyncArea): String? = withContext(Dispatchers.IO) {
        try {
            val file = folder(uri)?.findFile(area.fileName) ?: return@withContext null
            "${file.length()}:${file.lastModified()}".takeIf { file.length() > 0 || file.lastModified() > 0 }
        } catch (e: Exception) {
            lost(e, null)
        }
    }

    override suspend fun conflictCopies(uri: String): List<ConflictCopy>? = withContext(Dispatchers.IO) {
        val root = folder(uri) ?: return@withContext null
        try {
            root.listFiles().filter { it.isFile }.mapNotNull { file ->
                file.name?.takeIf(ConflictCopies::matches)?.let { ConflictCopy(it, "${file.length()}:${file.lastModified()}") }
            }.sortedBy { it.name }
        } catch (e: Exception) {
            lost(e, null)
        }
    }

    override suspend fun readCopy(uri: String, name: String): FolderRead = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext FolderRead.Lost
        if (!ConflictCopies.matches(name)) return@withContext FolderRead.Missing
        val file = folder.findFile(name) ?: return@withContext FolderRead.Missing
        readText(file)
    }

    override suspend fun deleteCopy(uri: String, name: String): Boolean? = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext null
        if (!ConflictCopies.matches(name)) return@withContext false
        val file = folder.findFile(name) ?: return@withContext true
        try {
            file.delete().also { if (!it) log.problem(ErrorArea.SYNC_FOLDER, "Conflict copy could not be deleted") }
        } catch (e: SecurityException) {
            lost(e, null)
        }
    }

    override suspend fun displayName(uri: String): String? = withContext(Dispatchers.IO) { folder(uri)?.name }

    override suspend fun list(uri: String): Map<String, Instant?>? = withContext(Dispatchers.IO) {
        val root = folder(uri) ?: return@withContext null
        val dir = root.findFile(ATTACHMENTS_DIR)?.takeIf { it.isDirectory } ?: return@withContext emptyMap()
        try {
            dir.listFiles().filter { it.isFile && it.name?.endsWith(TEMP_SUFFIX) == false }
                .mapNotNull { file -> file.name?.let { it to file.lastModified().takeIf { time -> time > 0 }?.let(Instant::ofEpochMilli) } }.toMap()
        } catch (e: Exception) {
            lost(e, null)
        }
    }

    override suspend fun sizes(uri: String): Map<String, Long>? = withContext(Dispatchers.IO) {
        val root = folder(uri) ?: return@withContext null
        val dir = root.findFile(ATTACHMENTS_DIR)?.takeIf { it.isDirectory } ?: return@withContext emptyMap()
        try {
            dir.listFiles().filter { it.isFile && it.name?.endsWith(TEMP_SUFFIX) == false }.mapNotNull { file -> file.name?.let { it to file.length() } }.toMap()
        } catch (e: Exception) {
            lost(e, null)
        }
    }

    override suspend fun read(uri: String, key: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = attachmentsDir(uri, create = false)?.findFile(key) ?: return@withContext null
        try {
            context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
        } catch (e: IOException) {
            lost(e, null)
        } catch (e: SecurityException) {
            lost(e, null)
        }
    }

    override suspend fun write(uri: String, key: String, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val dir = try {
            attachmentsDir(uri, create = true)
        } catch (e: Exception) {
            return@withContext lost(e, false)
        } ?: return@withContext false
        replace(dir, key, mimeOf(key), bytes)
    }

    override suspend fun delete(uri: String, key: String): Boolean = withContext(Dispatchers.IO) {
        val file = attachmentsDir(uri, create = false)?.findFile(key) ?: return@withContext true
        try {
            file.delete()
        } catch (e: SecurityException) {
            lost(e, false)
        }
    }

    /** The folder `attachments` next to the sync file (AT-04); made on the first file. */
    private fun attachmentsDir(uri: String, create: Boolean): DocumentFile? {
        val root = folder(uri) ?: return null
        return root.findFile(ATTACHMENTS_DIR)?.takeIf { it.isDirectory } ?: if (create) root.createDirectory(ATTACHMENTS_DIR) else null
    }

    private fun mimeOf(key: String) = if (key.endsWith(".pdf")) "application/pdf" else "image/jpeg"

    /** The folder, or null when the permission is gone or the folder was moved or deleted. */
    private fun folder(uri: String): DocumentFile? = try {
        DocumentFile.fromTreeUri(context, uri.toUri())?.takeIf { it.exists() && it.isDirectory }
    } catch (e: SecurityException) {
        lost(e, null)
    } catch (e: IllegalArgumentException) {
        lost(e, null)
    }

    /** ER-03: the cause goes to the error log; the sync shows "Connection lost" (SY-06). */
    private fun <T> lost(error: Throwable, result: T): T {
        log.error(ErrorArea.SYNC_FOLDER, error)
        return result
    }

    companion object {
        /** The beekeeping area of sync format 2 (LO-03, ADR 0032); a file of format 1 is not looked at. */
        val FILE_NAME = SyncArea.Bees.fileName
        private const val MIME_TYPE = "application/gzip"

        /** SY-33: a file is written under this suffix first, then renamed; never a conflict copy (no `.json.gz` at the end). */
        const val TEMP_SUFFIX = ".tmp"
        private const val TEMP_MIME = "application/octet-stream"

        /** AT-04: the files of the attachments, next to the sync file. */
        const val ATTACHMENTS_DIR = "attachments"
    }
}
