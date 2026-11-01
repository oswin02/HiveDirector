package de.oswaldpitscheider.hivedirector.feature.labels

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

/** Writes the label PDF for sharing or into a file the user picked (QR-16). */
internal object LabelFiles {
    /** The PDF in the app's cache, as a content URI other apps may read, wrapped in the share sheet. */
    fun shareIntent(context: Context, fileName: String, write: (OutputStream) -> Unit): Intent {
        val dir = File(context.cacheDir, "labels").apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(write)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.labels", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(PDF)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null)
    }

    /** Into a file chosen in the system file dialog. */
    fun save(context: Context, uri: Uri, write: (OutputStream) -> Unit) {
        val out = context.contentResolver.openOutputStream(uri) ?: error("No output for $uri")
        out.use(write)
    }

    const val PDF = "application/pdf"
}
