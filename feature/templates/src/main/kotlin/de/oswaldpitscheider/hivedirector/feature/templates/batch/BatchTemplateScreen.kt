package de.oswaldpitscheider.hivedirector.feature.templates.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.BatchSummaryDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PurchasePicker
import de.oswaldpitscheider.hivedirector.core.ui.component.RadioRow
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.feature.templates.R
import de.oswaldpitscheider.hivedirector.feature.templates.label
import de.oswaldpitscheider.hivedirector.feature.templates.message
import java.util.UUID

/** TP-20, TP-22, TP-23: chooses a template for the selected colonies, asks for missing withdrawal days, shows the summary. */
@Composable
internal fun BatchTemplateScreen(
    colonyIds: List<UUID>,
    onClose: () -> Unit,
    viewModel: BatchTemplateViewModel = hiltViewModel<BatchTemplateViewModel, BatchTemplateViewModel.Factory>(
        key = "batch/$colonyIds",
        creationCallback = { it.create(colonyIds) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.templates_batch_title), onBack = onClose) }) { padding ->
        if (state.templates.isEmpty()) {
            EmptyMessage(stringResource(R.string.templates_batch_no_templates), Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(pluralStringResource(R.plurals.templates_batch_for_colonies, state.count, state.count), style = MaterialTheme.typography.titleMedium)
            state.templates.forEach { template ->
                RadioRow(
                    label = "${template.name} · ${stringResource(template.kind.label())}",
                    selected = template.meta.id == state.selected,
                    onClick = { viewModel.choose(template.meta.id) },
                )
            }
            // TR-09: the purchase of the medicine, once for the batch.
            if (state.offersPurchase) PurchasePicker(state.purchases, state.purchaseId, viewModel::choosePurchase)
            // TP-22: starts empty, never pre-filled (RM-11).
            if (state.needsWithdrawalDays) {
                FormTextField(
                    label = stringResource(R.string.templates_withdrawal_days),
                    value = state.withdrawalDays,
                    onValueChange = viewModel::setWithdrawalDays,
                    error = state.errors[BatchField.WITHDRAWAL_DAYS]?.let { stringResource(it.message()) },
                    wholeNumber = true,
                    hint = stringResource(R.string.templates_withdrawal_days_batch_hint),
                )
            }
            Button(onClick = viewModel::apply, enabled = state.selected != null, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.templates_batch_apply))
            }
        }
    }
    state.summary?.let { summary -> Summary(summary, viewModel::undoAll, onClose) }
}

@Composable
private fun Summary(summary: BatchSummary, onUndoAll: () -> Unit, onDone: () -> Unit) {
    val count = summary.saved.size
    val withoutRecord = stringResource(R.string.templates_batch_not_saved)
    BatchSummaryDialog(
        title = pluralStringResource(R.plurals.templates_batch_saved, count, count),
        saved = summary.saved.map { colonyLabel(it.name) },
        notices = summary.notSaved.map { "${colonyLabel(it.name)}: $withoutRecord" },
        undone = summary.undone?.let { pluralStringResource(R.plurals.templates_batch_removed, it.removed, it.removed) },
        keptTitle = stringResource(R.string.templates_batch_kept),
        kept = summary.undone?.kept.orEmpty().map { colonyLabel(it.name) },
        onUndoAll = if (summary.canUndo) onUndoAll else null,
        onDone = onDone,
    )
}
