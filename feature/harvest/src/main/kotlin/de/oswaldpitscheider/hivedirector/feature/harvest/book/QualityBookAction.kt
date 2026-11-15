package de.oswaldpitscheider.hivedirector.feature.harvest.book

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.io.File
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * HQ-11: the dialogs of "Operation book": the choice of the year, the message for a year without records, the failure and the
 * share dialog for the finished PDF. [open] is raised by the menu entry of the batch list.
 */
@Composable
internal fun QualityBookAction(open: Boolean, onOpened: () -> Unit, viewModel: QualityBookViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(open) {
        if (open) {
            viewModel.choose()
            onOpened()
        }
    }
    LaunchedEffect(state.shareAddress) {
        state.shareAddress?.let { path ->
            share(context, File(path))
            viewModel.shown()
        }
    }
    LaunchedEffect(state.exportFailed) {
        if (state.exportFailed) {
            Toast.makeText(context, R.string.harvest_book_failed, Toast.LENGTH_LONG).show()
            viewModel.shown()
        }
    }
    state.emptyYear?.let { year ->
        AlertDialog(
            onDismissRequest = viewModel::shown,
            title = { Text(stringResource(R.string.harvest_book_menu)) },
            text = { Text(stringResource(R.string.harvest_book_empty, year)) },
            confirmButton = { TextButton(onClick = viewModel::shown) { Text(stringResource(UiR.string.core_ui_ok)) } },
        )
    }
    if (state.choosing) {
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(stringResource(R.string.harvest_book_choose_year)) },
            text = {
                androidx.compose.foundation.layout.Column {
                    state.years.forEach { year -> TextButton(onClick = { viewModel.export(year) }) { Text(year.toString()) } }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}

private fun share(context: Context, file: File) {
    try {
        context.startActivity(CacheFileSharing.shareFile(context, "qualitybook", file, "application/pdf"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.harvest_book_failed, Toast.LENGTH_LONG).show()
    }
}
