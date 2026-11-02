package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import de.oswaldpitscheider.hivedirector.core.ui.layout.ContentWidth
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelRect
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Labels for the selected hives, or in advance when [hiveIds] is null: preview, share or save as PDF (QR-10, QR-16, QR-19). */
@Composable
internal fun LabelExportScreen(
    hiveIds: List<UUID>?,
    onClose: () -> Unit,
    viewModel: LabelExportViewModel = hiltViewModel<LabelExportViewModel, LabelExportViewModel.Factory>(
        key = "labels/$hiveIds",
        creationCallback = { it.create(hiveIds) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val failed = stringResource(R.string.labels_error_failed)
    val fileName = stringResource(R.string.labels_file_name)
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LabelFiles.PDF)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { LabelFiles.save(context, uri, viewModel::writePdf) } }
                .onSuccess { viewModel.exported(saved = true) }
                .onFailure {
                    viewModel.exportFailed(it)
                    snackbar.showSnackbar(failed)
                }
        }
    }
    val share = {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { LabelFiles.shareIntent(context, fileName, viewModel::writePdf) } }
                .onSuccess {
                    context.startActivity(it)
                    viewModel.exported(saved = false)
                }
                .onFailure {
                    viewModel.exportFailed(it)
                    snackbar.showSnackbar(failed)
                }
        }
    }

    val title = if (hiveIds == null) R.string.labels_in_advance_title else R.string.labels_title
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(title), onBack = onClose) },
        snackbarHost = { SnackbarHost(snackbar) },
        // LS-04: the label page keeps its proportions.
        maxContentWidth = ContentWidth.LABEL_PAGE,
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.advance?.let { form -> AdvanceFields(form, state, viewModel::updateAdvance) }
            if (state.labels.isNotEmpty()) {
                val pages = pluralStringResource(R.plurals.labels_pages, state.pages, state.pages)
                Text(pluralStringResource(R.plurals.labels_summary, state.labels.size, state.labels.size, pages), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.labels_cutting_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { share() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.labels_share)) }
                    OutlinedButton(onClick = { save.launch(fileName) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.labels_save)) }
                }
                LabelPdf.pages(state.page, state.labels).forEachIndexed { index, page -> PagePreview(index + 1, page) }
            }
        }
    }
}

@Composable
private fun AdvanceFields(form: AdvanceForm, state: LabelExportState, onChange: (AdvanceForm) -> Unit) {
    Text(stringResource(R.string.labels_in_advance_hint), style = MaterialTheme.typography.bodyMedium)
    FormTextField(stringResource(R.string.labels_prefix), form.prefix, { onChange(form.copy(prefix = it)) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            FormTextField(stringResource(R.string.labels_from), form.from, { onChange(form.copy(from = it)) }, wholeNumber = true)
        }
        Column(Modifier.weight(1f)) {
            FormTextField(stringResource(R.string.labels_to), form.to, { onChange(form.copy(to = it)) }, wholeNumber = true)
        }
    }
    state.error?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    if (state.skipped.isNotEmpty()) {
        Text(stringResource(R.string.labels_skipped, state.skipped.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
    }
}

/** One A4 page drawn like the PDF, scaled to the screen width. */
@Composable
private fun PagePreview(number: Int, labels: List<Pair<LabelRect, LabelContent>>) {
    val description = stringResource(R.string.labels_page_preview, number)
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(LabelPdf.PAGE_WIDTH_PT.toFloat() / LabelPdf.PAGE_HEIGHT_PT)
            .background(Color.White)
            .semantics { contentDescription = description },
    ) {
        drawIntoCanvas { canvas ->
            val scale = size.width / LabelPdf.PAGE_WIDTH_PT
            canvas.nativeCanvas.save()
            canvas.nativeCanvas.scale(scale, scale)
            LabelPdf.drawPage(canvas.nativeCanvas, labels)
            canvas.nativeCanvas.restore()
        }
    }
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.LABEL_RANGE_TOO_LARGE -> R.string.labels_error_range_large
    ValidationError.HIVE_NUMBER_CONTAINS_PIPE -> R.string.labels_error_number_pipe
    ValidationError.HIVE_NUMBER_TOO_LONG -> R.string.labels_error_number_long
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    else -> R.string.labels_error_range
}
