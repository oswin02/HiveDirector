package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCompression
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * The sync file in a folder chosen through the system dialog (SAF, ADR 0002). Any provider works:
 * Google Drive, Nextcloud, OneDrive or local storage (SY-03). A folder that cannot be reached any more is "lost" (SY-06).
 */
class SafSyncFolder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val log: ErrorLog,
) : SyncFolder {

    override suspend fun read(uri: String): FolderRead = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext FolderRead.Lost
        val file = folder.findFile(FILE_NAME) ?: return@withContext FolderRead.Missing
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

    override suspend fun write(uri: String, text: String): Boolean = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext false
        try {
            val file = folder.findFile(FILE_NAME) ?: folder.createFile(MIME_TYPE, FILE_NAME) ?: return@withContext false
            // "wt" truncates, so a shorter file leaves nothing of the old one behind.
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(SyncFileCompression.compress(text)) } ?: return@withContext false
            true
        } catch (e: IOException) {
            lost(e, false)
        } catch (e: SecurityException) {
            lost(e, false)
        }
    }

    override suspend fun displayName(uri: String): String? = withContext(Dispatchers.IO) { folder(uri)?.name }

    /** The folder, or null when the permission is gone or the folder was moved or deleted. */
    private fun folder(uri: String): DocumentFile? = try {
        DocumentFile.fromTreeUri(context, Uri.parse(uri))?.takeIf { it.exists() && it.isDirectory }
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
        const val FILE_NAME = "hivedirector-bees.json.gz"
        private const val MIME_TYPE = "application/gzip"
    }
}
