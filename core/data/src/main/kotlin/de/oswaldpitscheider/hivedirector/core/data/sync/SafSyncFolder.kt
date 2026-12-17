package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import androidx.core.net.toUri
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
        val file = folder.findFile(area.fileName) ?: return@withContext FolderRead.Missing
        try {
            context.contentResolver.openInputStream(file.uri)?.use { input ->
                val bytes = input.readBytes()
                // A file that is not gzip goes on as text, so the codec reports it as damaged (SY-07).
                FolderRead.Content(SyncFileCompression.decompress(bytes) ?: bytes.decodeToString())
            } ?: FolderRead.Lost
        } catch (e: IOException) {
            lost(e, FolderRead.Lost)
        } catch (e: SecurityException) {
            lost(e, FolderRead.Lost)
        }
    }

    override suspend fun write(uri: String, text: String, area: SyncArea): Boolean = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext false
        try {
            val file = folder.findFile(area.fileName) ?: folder.createFile(MIME_TYPE, area.fileName) ?: return@withContext false
            // "wt" truncates, so a shorter file leaves nothing of the old one behind.
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(SyncFileCompression.compress(text)) } ?: return@withContext false
            true
        } catch (e: IOException) {
            lost(e, false)
        } catch (e: SecurityException) {
            lost(e, false)
        }
    }

    override suspend fun exists(uri: String, area: SyncArea): Boolean? = withContext(Dispatchers.IO) {
        folder(uri)?.let { it.findFile(area.fileName) != null }
    }

    override suspend fun stamp(uri: String, area: SyncArea): String? = withContext(Dispatchers.IO) {
        val file = folder(uri)?.findFile(area.fileName) ?: return@withContext null
        "${file.length()}:${file.lastModified()}".takeIf { file.length() > 0 || file.lastModified() > 0 }
    }

    override suspend fun conflictCopies(uri: String): List<ConflictCopy>? = withContext(Dispatchers.IO) {
        val root = folder(uri) ?: return@withContext null
        try {
            root.listFiles().filter { it.isFile }.mapNotNull { file ->
                file.name?.takeIf(ConflictCopies::matches)?.let { ConflictCopy(it, "${file.length()}:${file.lastModified()}") }
            }.sortedBy { it.name }
        } catch (e: SecurityException) {
            lost(e, null)
        }
    }

    override suspend fun readCopy(uri: String, name: String): FolderRead = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext FolderRead.Lost
        if (!ConflictCopies.matches(name)) return@withContext FolderRead.Missing
        val file = folder.findFile(name) ?: return@withContext FolderRead.Missing
        try {
            context.contentResolver.openInputStream(file.uri)?.use { input ->
                val bytes = input.readBytes()
                FolderRead.Content(SyncFileCompression.decompress(bytes) ?: bytes.decodeToString())
            } ?: FolderRead.Lost
        } catch (e: IOException) {
            lost(e, FolderRead.Lost)
        } catch (e: SecurityException) {
            lost(e, FolderRead.Lost)
        }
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
            dir.listFiles().filter { it.isFile }.mapNotNull { file -> file.name?.let { it to file.lastModified().takeIf { time -> time > 0 }?.let(Instant::ofEpochMilli) } }.toMap()
        } catch (e: SecurityException) {
            lost(e, null)
        }
    }

    override suspend fun sizes(uri: String): Map<String, Long>? = withContext(Dispatchers.IO) {
        val root = folder(uri) ?: return@withContext null
        val dir = root.findFile(ATTACHMENTS_DIR)?.takeIf { it.isDirectory } ?: return@withContext emptyMap()
        try {
            dir.listFiles().filter { it.isFile }.mapNotNull { file -> file.name?.let { it to file.length() } }.toMap()
        } catch (e: SecurityException) {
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
        val dir = attachmentsDir(uri, create = true) ?: return@withContext false
        try {
            val file = dir.findFile(key) ?: dir.createFile(mimeOf(key), key) ?: return@withContext false
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(bytes) } ?: return@withContext false
            true
        } catch (e: IOException) {
            lost(e, false)
        } catch (e: SecurityException) {
            lost(e, false)
        }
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
    private fun <T> lost(error: Exception, result: T): T {
        log.error(ErrorArea.SYNC_FOLDER, error)
        return result
    }

    companion object {
        /** The beekeeping area of sync format 2 (LO-03, ADR 0032); a file of format 1 is not looked at. */
        val FILE_NAME = SyncArea.Bees.fileName
        private const val MIME_TYPE = "application/gzip"

        /** AT-04: the files of the attachments, next to the sync file. */
        const val ATTACHMENTS_DIR = "attachments"
    }
}
