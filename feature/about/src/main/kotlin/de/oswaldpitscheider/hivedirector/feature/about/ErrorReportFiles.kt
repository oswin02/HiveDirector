package de.oswaldpitscheider.hivedirector.feature.about

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorReport
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing

/** Shares the error report from the cache (ER-05); its own class so it never clashes with another provider. */
class ErrorReportFileProvider : FileProvider()

/** ER-05: the report as a text file in Android's share sheet; the beekeeper picks the app and the recipient. */
internal object ErrorReportFiles {
    fun shareIntent(context: Context, text: String): Intent = CacheFileSharing.shareIntent(
        context,
        authoritySuffix = "errorreport",
        folder = "error-report",
        fileName = ErrorReport.FILE_NAME,
        mimeType = "text/plain",
        subject = "HiveDirector error report",
    ) { it.write(text.encodeToByteArray()) }
}
