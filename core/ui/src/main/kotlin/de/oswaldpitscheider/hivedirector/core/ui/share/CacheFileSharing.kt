package de.oswaldpitscheider.hivedirector.core.ui.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

/**
 * Shares a file that the app writes into a folder of its cache, through the calling module's own FileProvider,
 * registered with the authority `<package>.<authoritySuffix>` for that cache folder (QR-16, ER-05).
 */
object CacheFileSharing {
    fun shareIntent(
        context: Context,
        authoritySuffix: String,
        folder: String,
        fileName: String,
        mimeType: String,
        subject: String? = null,
        write: (OutputStream) -> Unit,
    ): Intent {
        val dir = File(context.cacheDir, folder).apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(write)
        return shareFile(context, authoritySuffix, file, mimeType, subject)
    }

    /** The share sheet for a file that is in the cache folder served by the provider already (TR-05, TT-07, VL-08). */
    fun shareFile(context: Context, authoritySuffix: String, file: File, mimeType: String, subject: String? = null): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.$authoritySuffix", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(mimeType)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        subject?.let { send.putExtra(Intent.EXTRA_SUBJECT, it) }
        return Intent.createChooser(send, null)
    }
}
