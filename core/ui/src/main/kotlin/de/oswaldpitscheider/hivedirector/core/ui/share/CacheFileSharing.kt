package de.oswaldpitscheider.hivedirector.core.ui.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

/**
 * Shares a file that the app writes into a folder of its cache, through the one [CacheFileProvider] (QR-16, ER-05).
 * The folder must be listed in `cache_paths.xml` (ADR 0107).
 */
object CacheFileSharing {
    /** The link other apps read [file] with; it lies in a shared folder of the cache. */
    fun uriOf(context: Context, file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    fun shareIntent(
        context: Context,
        folder: String,
        fileName: String,
        mimeType: String,
        subject: String? = null,
        write: (OutputStream) -> Unit,
    ): Intent {
        val dir = File(context.cacheDir, folder).apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(write)
        return shareFile(context, file, mimeType, subject)
    }

    /** The share sheet for a file that is in a shared cache folder already (TR-05, TT-07, VL-08). */
    fun shareFile(context: Context, file: File, mimeType: String, subject: String? = null): Intent {
        val send = Intent(Intent.ACTION_SEND)
            .setType(mimeType)
            .putExtra(Intent.EXTRA_STREAM, uriOf(context, file))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        subject?.let { send.putExtra(Intent.EXTRA_SUBJECT, it) }
        return Intent.createChooser(send, null)
    }
}
