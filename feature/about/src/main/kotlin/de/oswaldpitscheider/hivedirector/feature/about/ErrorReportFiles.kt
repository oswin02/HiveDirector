package de.oswaldpitscheider.hivedirector.feature.about

import android.content.Context
import android.content.Intent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorReport
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing

/** ER-05: the report as a text file in Android's share sheet; the beekeeper picks the app and the recipient. */
internal object ErrorReportFiles {
    fun shareIntent(context: Context, text: String): Intent = CacheFileSharing.shareIntent(
        context,
        folder = "error-report",
        fileName = ErrorReport.FILE_NAME,
        mimeType = "text/plain",
        subject = "HiveDirector error report",
    ) { it.write(text.encodeToByteArray()) }
}
