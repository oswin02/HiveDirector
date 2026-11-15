package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.share.AttachmentSharing
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.util.UUID

/** HQ-03, HQ-04, HQ-06: records a lab analysis of a batch, or edits one, with the values, their verdicts and the lab reports. */
@Composable
internal fun AnalysisEditScreen(
    batchId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    onTakePhoto: (remaining: Int) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: AnalysisEditViewModel = hiltViewModel<AnalysisEditViewModel, AnalysisEditViewModel.Factory>(
        key = "analysis/$batchId/$id",
        creationCallback = { it.create(batchId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.addReports(uris.map { it.toString() })
    }

    val title = if (state.isNew) R.string.harvest_analysis_new else R.string.harvest_analysis_edit
    ReadableScaffold(topBar = { AppTopBar(listOfNotNull(stringResource(title), state.batch?.code).joinToString(" · "), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnalysisFields(state, viewModel)
            ReportsSection(
                state = state,
                actions = ReportActions(
                    loadSaved = viewModel::reportBytes,
                    onTake = { onTakePhoto(Attachment.MAX_REPORTS_PER_ANALYSIS - state.reportCount) },
                    onChooseFile = { picker.launch(arrayOf("image/*", "application/pdf")) },
                    onOpenPdf = { openFile(context, it, Intent.ACTION_VIEW) },
                    onShare = { openFile(context, it, Intent.ACTION_SEND) },
                    onRequestRemove = viewModel::requestRemoveReport,
                    onConfirmRemove = viewModel::confirmRemoveReport,
                    onDismissRemove = viewModel::dismissRemoveReport,
                    onRemovePending = viewModel::removePending,
                    onDismissHint = viewModel::dismissHint,
                    onOpenSync = onOpenSync,
                    onMessageShown = viewModel::messageShown,
                ),
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_analysis_delete_title),
            text = stringResource(R.string.harvest_analysis_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun AnalysisFields(state: AnalysisEditState, viewModel: AnalysisEditViewModel) {
    val form = state.form
    DateField(
        label = stringResource(R.string.harvest_analysis_date),
        date = form.date,
        latest = state.today,
        error = state.errors.date?.let { stringResource(it.qualityMessage()) },
        onPick = { viewModel.update(form.copy(date = it)) },
    )
    FormTextField(stringResource(R.string.harvest_analysis_lab), form.lab, { viewModel.update(form.copy(lab = it)) })
    Text(stringResource(R.string.harvest_analysis_values), style = MaterialTheme.typography.titleMedium)
    state.errors.analysis?.let { Text(stringResource(it.qualityMessage()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    HoneyValue.entries.forEach { value ->
        val verdict = state.verdicts[value]
        FormTextField(
            label = stringResource(honeyValueLabel(value)),
            value = form.values[value].orEmpty(),
            onValueChange = { viewModel.update(form.copy(values = form.values + (value to it))) },
            error = state.errors.values[value]?.let { stringResource(it.qualityMessage()) },
            hint = verdict?.let { verdictLabel(it) },
        )
        if (verdict == Verdict.TOO_HIGH || verdict == Verdict.TOO_LOW) {
            Text(verdictLabel(verdict), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
    FormTextField(stringResource(R.string.harvest_analysis_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
}

/** Opens a PDF lab report in a viewer, or shares the stored file of an image. */
private fun openFile(context: Context, report: ReportItem, action: String) {
    val key = report.attachment.fileKey
    val mime = report.attachment.mimeType
    val intent = (if (action == Intent.ACTION_SEND) AttachmentSharing.shareIntent(context, key, mime) else AttachmentSharing.viewIntent(context, key, mime)) ?: return
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.harvest_report_no_viewer, Toast.LENGTH_LONG).show()
    }
}
