package de.oswaldpitscheider.hivedirector.feature.labels

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/** What a label screen needs from its ViewModel to hand the PDF over. */
interface LabelPdfSource {
    /** Runs [write] as one export at a time; null when one is running already. */
    suspend fun <T> export(saved: Boolean, write: suspend () -> T): Result<T>?

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    fun writePdf(out: OutputStream)
}

/** QR-16: the two ways the label PDF leaves the app. */
internal class LabelOutput(val share: () -> Unit, val save: () -> Unit)

/** Sharing and saving of the label screens: the file is written off the main thread, a failure shows in [snackbar]. */
@Composable
internal fun rememberLabelOutput(source: LabelPdfSource, snackbar: SnackbarHostState): LabelOutput {
    val context: Context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.labels_error_failed)
    val fileName = stringResource(R.string.labels_file_name)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LabelFiles.PDF)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source.export(saved = true) { withContext(Dispatchers.IO) { LabelFiles.save(context, uri, source::writePdf) } }
                ?.onFailure { snackbar.showSnackbar(failed) }
        }
    }
    val share: () -> Unit = {
        scope.launch {
            source.export(saved = false) { withContext(Dispatchers.IO) { LabelFiles.shareIntent(context, fileName, source::writePdf) } }
                ?.onSuccess { context.startActivity(it) }
                ?.onFailure { snackbar.showSnackbar(failed) }
        }
    }
    return LabelOutput(share, save = { save.launch(fileName) })
}
