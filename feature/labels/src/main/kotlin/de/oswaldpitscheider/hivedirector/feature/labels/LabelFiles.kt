package de.oswaldpitscheider.hivedirector.feature.labels

import android.content.Context
import android.content.Intent
import android.net.Uri
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import java.io.OutputStream

/** Writes the label PDF for sharing or into a file the user picked (QR-16). */
internal object LabelFiles {
    /** The PDF in the app's cache, as a content URI other apps may read, wrapped in the share sheet. */
    fun shareIntent(context: Context, fileName: String, write: (OutputStream) -> Unit): Intent =
        CacheFileSharing.shareIntent(context, authoritySuffix = "labels", folder = "labels", fileName = fileName, mimeType = PDF, write = write)

    /** Into a file chosen in the system file dialog. */
    fun save(context: Context, uri: Uri, write: (OutputStream) -> Unit) {
        val out = context.contentResolver.openOutputStream(uri) ?: error("No output for $uri")
        out.use(write)
    }

    const val PDF = "application/pdf"
}
