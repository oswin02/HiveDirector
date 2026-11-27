package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.BatchSummaryDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.PurchasePicker
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * TP-21: chooses a template (unless [templateId] is given), asks for missing withdrawal days, and scans hive after hive;
 * every colony gets its record at once. "Done" shows the summary with "Undo all" (TP-23).
 */
@Composable
internal fun ScanTemplateScreen(
    templateId: UUID?,
    onClose: () -> Unit,
    viewModel: ScanTemplateViewModel = hiltViewModel<ScanTemplateViewModel, ScanTemplateViewModel.Factory>(
        key = "scan-template/$templateId",
        creationCallback = { it.create(templateId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.confirmations) { if (state.confirmations > 0) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.scanner_template_title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.template == null -> Choose(state, viewModel::choose)
                !state.scanning -> Days(state, viewModel)
                else -> Scanning(state, viewModel)
            }
        }
    }
    state.notice?.let { notice -> NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss) }
    state.summary?.let { summary -> Summary(summary, viewModel::undoAll, onClose) }
}

@Composable
private fun Choose(state: ScanTemplateState, onChoose: (UUID) -> Unit) {
    if (state.templates.isEmpty()) {
        Text(stringResource(R.string.scanner_template_none), modifier = Modifier.padding(16.dp))
        return
    }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.scanner_template_choose), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
        state.templates.forEach { template ->
            ListItem(
                headlineContent = { Text(template.name) },
                supportingContent = { Text(stringResource(template.kind.label())) },
                modifier = Modifier.clickable { onChoose(template.meta.id) },
            )
            HorizontalDivider()
        }
    }
}

/** The step before the camera: the purchase of the medicine (TR-09) and, asked once, the withdrawal days; they start empty (TP-22, RM-11). */
@Composable
private fun Days(state: ScanTemplateState, viewModel: ScanTemplateViewModel) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(state.template?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
        if (state.offersPurchase) PurchasePicker(state.purchases, state.purchaseId, viewModel::choosePurchase)
        if (state.needsWithdrawalDays) {
            FormTextField(
                label = stringResource(R.string.scanner_template_withdrawal_days),
                value = state.withdrawalDays,
                onValueChange = viewModel::setWithdrawalDays,
                error = state.errors[ScanTemplateField.WITHDRAWAL_DAYS]?.let { stringResource(it.message()) },
                wholeNumber = true,
                hint = stringResource(R.string.scanner_template_withdrawal_days_hint),
            )
        }
        Button(onClick = viewModel::start) { Text(stringResource(R.string.scanner_template_start)) }
    }
}

@Composable
private fun Scanning(state: ScanTemplateState, viewModel: ScanTemplateViewModel) {
    CameraPermissionGate {
        Box(Modifier.fillMaxSize()) {
            ScanCamera(onCode = viewModel::onCode)
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.scanner_template_hint, state.template?.name.orEmpty()), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                state.lastSaved?.let {
                    Text(stringResource(R.string.scanner_template_last, colonyLabel(it.name)), color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = viewModel::finish, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scanner_select_done)) }
            }
        }
    }
}

@Composable
private fun Summary(summary: ScanTemplateSummary, onUndoAll: () -> Unit, onDone: () -> Unit) {
    val count = summary.saved.size
    BatchSummaryDialog(
        title = pluralStringResource(R.plurals.scanner_template_saved, count, count),
        saved = summary.saved.map { colonyLabel(it.name) },
        notices = summary.notices.map { noticeText(it) },
        undone = summary.undone?.let { pluralStringResource(R.plurals.scanner_template_removed, it.removed, it.removed) },
        keptTitle = stringResource(R.string.scanner_template_kept),
        kept = summary.undone?.kept.orEmpty().map { colonyLabel(it.name) },
        onUndoAll = if (summary.canUndo) onUndoAll else null,
        onDone = onDone,
    )
}

private fun TemplateKind.label(): Int = when (this) {
    TemplateKind.TREATMENT -> R.string.scanner_template_kind_treatment
    TemplateKind.TASK -> R.string.scanner_template_kind_task
    TemplateKind.INSPECTION -> R.string.scanner_template_kind_inspection
    TemplateKind.FEEDING -> R.string.scanner_template_kind_feeding
}

private fun ValidationError.message(): Int = when (this) {
    ValidationError.WITHDRAWAL_DAYS_MISSING -> R.string.scanner_template_error_days_missing
    else -> UiR.string.core_ui_error_number_format
}
