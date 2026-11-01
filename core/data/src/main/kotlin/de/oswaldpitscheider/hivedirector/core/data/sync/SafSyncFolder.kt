package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * The sync file in a folder chosen through the system dialog (SAF, ADR 0002). Any provider works:
 * Google Drive, Nextcloud, OneDrive or local storage (SY-03). A folder that cannot be reached any more is "lost" (SY-06).
 */
class SafSyncFolder @Inject constructor(@ApplicationContext private val context: Context) : SyncFolder {

    override suspend fun read(uri: String): FolderRead = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext FolderRead.Lost
        val file = folder.findFile(FILE_NAME) ?: return@withContext FolderRead.Missing
        try {
            context.contentResolver.openInputStream(file.uri)?.use { FolderRead.Content(it.readBytes().decodeToString()) }
                ?: FolderRead.Lost
        } catch (_: IOException) {
            FolderRead.Lost
        } catch (_: SecurityException) {
            FolderRead.Lost
        }
    }

    override suspend fun write(uri: String, text: String): Boolean = withContext(Dispatchers.IO) {
        val folder = folder(uri) ?: return@withContext false
        try {
            val file = folder.findFile(FILE_NAME) ?: folder.createFile(MIME_TYPE, FILE_NAME) ?: return@withContext false
            // "wt" truncates, so a shorter file leaves nothing of the old one behind.
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(text.encodeToByteArray()) } ?: return@withContext false
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    override suspend fun displayName(uri: String): String? = withContext(Dispatchers.IO) { folder(uri)?.name }

    /** The folder, or null when the permission is gone or the folder was moved or deleted. */
    private fun folder(uri: String): DocumentFile? = try {
        DocumentFile.fromTreeUri(context, Uri.parse(uri))?.takeIf { it.exists() && it.isDirectory }
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    companion object {
        const val FILE_NAME = "hivedirector-sync.json"
        private const val MIME_TYPE = "application/json"
    }
}
