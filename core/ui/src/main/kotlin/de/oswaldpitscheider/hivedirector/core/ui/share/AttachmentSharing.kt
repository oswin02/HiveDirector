package de.oswaldpitscheider.hivedirector.core.ui.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.ui.R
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

    /**
     * Opens the file with [fileKey] in a viewer or, with [share], hands it to the share sheet; when no app on the phone takes
     * it, the beekeeper is told so. Nothing happens for a file that is not there (AT-07 says so on the screen).
     */
    fun open(context: Context, fileKey: String, mimeType: String, share: Boolean, log: ErrorLog?) {
        val intent = (if (share) shareIntent(context, fileKey, mimeType) else viewIntent(context, fileKey, mimeType)) ?: return
        if (!start(context, intent, log)) Toast.makeText(context, R.string.core_ui_no_app_for_file, Toast.LENGTH_LONG).show()
    }

    /** Starts [intent]; when no app takes it, the log gets a problem without the name of the file (ER-01, ER-02). */
    fun start(context: Context, intent: Intent, log: ErrorLog?): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        log?.problem(ErrorArea.ATTACHMENTS, "No app to open an attachment of type ${intent.type}")
        false
    }

    private fun uriOf(context: Context, fileKey: String) =
        File(File(context.filesDir, "attachments"), fileKey).takeIf { it.exists() }?.let { FileProvider.getUriForFile(context, authority(context), it) }
}
