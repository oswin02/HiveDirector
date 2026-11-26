package de.oswaldpitscheider.hivedirector.feature.harvest.batch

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
import de.oswaldpitscheider.hivedirector.core.ui.diagnostics.LocalErrorLog
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlock
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockActions
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockTexts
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
    val log = LocalErrorLog.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.reports.add(uris.map { it.toString() })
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
            val reports by viewModel.reports.state.collectAsStateWithLifecycle()
            AttachmentBlock(
                state = reports,
                limit = viewModel.reports.limit,
                texts = AttachmentBlockTexts(
                    title = stringResource(R.string.harvest_report_title, reports.count, viewModel.reports.limit),
                    limit = stringResource(R.string.harvest_report_limit),
                    removeText = stringResource(R.string.harvest_report_remove_text),
                ),
                actions = AttachmentBlockActions(
                    loadSaved = viewModel.reports::bytes,
                    onLoad = viewModel.reports::load,
                    onTake = { onTakePhoto(viewModel.reports.limit - reports.count) },
                    onChooseFile = { picker.launch(arrayOf("image/*", "application/pdf")) },
                    onOpenPdf = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = false, log) },
                    onShare = { AttachmentSharing.open(context, it.fileKey, it.mimeType, share = true, log) },
                    onRequestRemove = viewModel.reports::requestRemove,
                    onConfirmRemove = viewModel.reports::confirmRemove,
                    onDismissRemove = viewModel.reports::dismissRemove,
                    onRemovePending = viewModel.reports::removePending,
                    onDismissHint = viewModel::dismissHint,
                    onOpenSync = onOpenSync,
                    onMessageShown = viewModel.reports::messageShown,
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
        AnalysisValueField(
            label = stringResource(honeyValueLabel(value)),
            value = form.values[value].orEmpty(),
            verdict = state.verdicts[value],
            error = state.errors.values[value]?.let { stringResource(it.qualityMessage()) },
            onValueChange = { viewModel.update(form.copy(values = form.values + (value to it))) },
        )
    }
    FormTextField(stringResource(R.string.harvest_analysis_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
}


/** HQ-04: one value of an analysis with its verdict against the limit below the field. */
@Composable
internal fun AnalysisValueField(label: String, value: String, verdict: Verdict?, error: String?, onValueChange: (String) -> Unit) {
    val outside = verdict?.takeIf { it == Verdict.TOO_HIGH || it == Verdict.TOO_LOW }
    // A value outside the limit is said once, in red below the field; the others in grey as the hint of the field.
    FormTextField(label = label, value = value, onValueChange = onValueChange, error = error, hint = verdict?.takeIf { outside == null }?.let { verdictLabel(it) })
    outside?.let { Text(verdictLabel(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
}
