package de.oswaldpitscheider.hivedirector.core.ui.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Hands a stored attachment file to the share sheet or to a viewer (PH-03, AT-05). */
object AttachmentSharing {
    /** The authority of the provider, `<package>.attachments`. */
    fun authority(context: Context): String = "${context.packageName}.attachments"

    /** The share sheet for the file with [fileKey], or null when the file is not there. */
    fun shareIntent(context: Context, fileKey: String, mimeType: String): Intent? {
        val uri = uriOf(context, fileKey) ?: return null
        val send = Intent(Intent.ACTION_SEND).setType(mimeType).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null)
    }

    /** An intent that opens the file with a viewer, or null when the file is not there. */
    fun viewIntent(context: Context, fileKey: String, mimeType: String): Intent? {
        val uri = uriOf(context, fileKey) ?: return null
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun uriOf(context: Context, fileKey: String) =
        File(File(context.filesDir, "attachments"), fileKey).takeIf { it.exists() }?.let { FileProvider.getUriForFile(context, authority(context), it) }
}
