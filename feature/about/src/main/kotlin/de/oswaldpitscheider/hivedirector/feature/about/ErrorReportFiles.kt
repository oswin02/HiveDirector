package de.oswaldpitscheider.hivedirector.feature.about

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorReport
import java.io.File

/** Shares the error report from the cache (ER-05); its own class so it never clashes with another provider. */
class ErrorReportFileProvider : FileProvider()

/** ER-05: the report as a text file in Android's share sheet; the beekeeper picks the app and the recipient. */
internal object ErrorReportFiles {
    fun shareIntent(context: Context, text: String): Intent {
        val dir = File(context.cacheDir, "error-report").apply { mkdirs() }
        val file = File(dir, ErrorReport.FILE_NAME).apply { writeText(text) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.errorreport", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "HiveDirector error report")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, null)
    }
}
