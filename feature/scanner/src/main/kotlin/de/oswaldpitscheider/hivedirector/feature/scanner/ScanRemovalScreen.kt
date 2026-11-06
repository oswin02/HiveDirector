package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import androidx.compose.ui.platform.LocalConfiguration
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyRemovals
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.CountField
import de.oswaldpitscheider.hivedirector.core.ui.format.formatKilograms
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.BatchSummaryDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * HV-14: asks once for date, person and honey type, then scans hive after hive; for each colony the combs or the kg are
 * entered and the scanner is ready for the next hive. "Done" shows the summary with "Undo all".
 */
@Composable
internal fun ScanRemovalScreen(onClose: () -> Unit, viewModel: ScanRemovalViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.confirmations) { if (state.confirmations > 0) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.scanner_removal_title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (state.scanning) Scanning(state, viewModel) else Setup(state, viewModel)
        }
    }
    state.pending?.let { pending -> EntryPanel(state, pending, viewModel) }
    state.notice?.let { notice -> NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss) }
    state.summary?.let { summary -> Summary(summary, viewModel::undoAll, onClose) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Setup(state: ScanRemovalState, viewModel: ScanRemovalViewModel) {
    val setup = state.setup
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateField(
            label = stringResource(R.string.scanner_removal_date),
            date = setup.date,
            latest = state.today,
            error = state.setupError?.let { stringResource(UiR.string.core_ui_error_date_future) },
            onPick = { viewModel.setSetup(setup.copy(date = it)) },
        )
        PersonField(
            label = stringResource(UiR.string.core_ui_person),
            none = stringResource(UiR.string.core_ui_person_none),
            options = state.persons,
            selected = setup.personId,
            onSelect = { viewModel.setSetup(setup.copy(personId = it)) },
        )
        Column {
            FormTextField(
                label = stringResource(R.string.scanner_removal_honey_type),
                value = setup.honeyType,
                onValueChange = { viewModel.setSetup(setup.copy(honeyType = it)) },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.honeyTypes.forEach { type -> AssistChip(onClick = { viewModel.setSetup(setup.copy(honeyType = type)) }, label = { Text(type) }) }
            }
        }
        Button(onClick = viewModel::start, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scanner_template_start)) }
    }
}

@Composable
private fun Scanning(state: ScanRemovalState, viewModel: ScanRemovalViewModel) {
    val context = LocalContext.current
    val camera = remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).camera() }
    CameraPermissionGate {
        Box(Modifier.fillMaxSize()) {
            camera.Preview(onCode = viewModel::onCode, modifier = Modifier.fillMaxSize())
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.scanner_removal_hint), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                state.lastSaved?.let {
                    Text(stringResource(R.string.scanner_removal_last, colonyLabel(it.name)), color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = viewModel::finish, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scanner_select_done)) }
            }
        }
    }
}

/** The amount of the scanned colony: full combs, or the weighed kg (HV-13). */
@Composable
private fun EntryPanel(state: ScanRemovalState, pending: PendingRemoval, viewModel: ScanRemovalViewModel) {
    val entry = state.entry
    val estimate = HoneyRemovals.estimate(entry.combs, pending.combWeight)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = viewModel::skip,
        title = { Text(colonyLabel(pending.colony.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // A colony scanned again changes the removal it has from this run.
                if (pending.removalId != null) Text(stringResource(R.string.scanner_removal_change_hint), style = MaterialTheme.typography.bodyMedium)
                CountField(
                    label = stringResource(R.string.scanner_removal_combs),
                    value = entry.combs,
                    onValueChange = { viewModel.setEntry(entry.copy(combs = it)) },
                    range = HarvestRemoval.COMBS,
                    error = state.entryError?.takeIf { it.isCombsError() }?.let { stringResource(it.message()) },
                    hint = stringResource(R.string.scanner_removal_combs_hint),
                )
                // HV-17: the estimate follows the combs while they are typed.
                estimate?.let {
                    Text(stringResource(R.string.scanner_removal_estimate, formatKilograms(it, LocalConfiguration.current.locales[0])), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                FormTextField(
                    label = stringResource(R.string.scanner_removal_amount),
                    value = entry.amountKg,
                    onValueChange = { viewModel.setEntry(entry.copy(amountKg = it)) },
                    error = state.entryError?.takeIf { !it.isCombsError() }?.let { stringResource(it.message()) },
                    placeholder = estimate?.let { formatKilograms(it, LocalConfiguration.current.locales[0]) },
                )
            }
        },
        confirmButton = { Button(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = { OutlinedButton(onClick = viewModel::skip) { Text(stringResource(R.string.scanner_removal_skip)) } },
    )
}

@Composable
private fun Summary(summary: ScanRemovalSummary, onUndoAll: () -> Unit, onDone: () -> Unit) {
    val count = summary.saved.size
    BatchSummaryDialog(
        title = pluralStringResource(R.plurals.scanner_removal_saved, count, count),
        saved = summary.saved.map { colonyLabel(it.name) },
        notices = summary.notices.map { noticeText(it) },
        undone = summary.undone?.let { pluralStringResource(R.plurals.scanner_removal_removed, it.removed, it.removed) },
        keptTitle = stringResource(R.string.scanner_template_kept),
        kept = summary.undone?.kept.orEmpty().map { colonyLabel(it.name) },
        onUndoAll = if (summary.canUndo) onUndoAll else null,
        onDone = onDone,
    )
}

private fun ValidationError.isCombsError() = this == ValidationError.REMOVAL_AMOUNT_MISSING ||
    this == ValidationError.COMBS_OUT_OF_RANGE || this == ValidationError.NUMBER_INVALID_FORMAT

private fun ValidationError.message(): Int = when (this) {
    ValidationError.REMOVAL_AMOUNT_MISSING -> R.string.scanner_removal_error_missing
    ValidationError.COMBS_OUT_OF_RANGE -> R.string.scanner_removal_error_range
    ValidationError.NUMBER_INVALID_FORMAT -> UiR.string.core_ui_error_number_format
    ValidationError.AMOUNT_NOT_POSITIVE -> R.string.scanner_removal_error_positive
    else -> R.string.scanner_removal_error_amount
}
