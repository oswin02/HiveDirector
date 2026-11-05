package de.oswaldpitscheider.hivedirector.feature.templates.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarHostState
import de.oswaldpitscheider.hivedirector.feature.templates.R
import java.util.UUID

/**
 * TP-10, TP-11: the quick actions of an active colony as buttons, at most four, more from "More actions". A tap saves
 * the record at once and offers "Undo"; a treatment without withdrawal days opens its form through [onOpenTreatmentForm].
 * Shown on the colony detail, below "Record inspection".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColonyQuickActions(
    colonyId: UUID,
    onOpenTreatmentForm: (templateId: UUID) -> Unit,
    viewModel: QuickActionsViewModel = hiltViewModel<QuickActionsViewModel, QuickActionsViewModel.Factory>(
        key = "quick/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OutcomeMessage(state.outcome, viewModel, onOpenTreatmentForm)
    if (state.actions.isEmpty) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        state.actions.shown.forEach { template ->
            FilledTonalButton(onClick = { viewModel.run(template) }) { Text(template.name) }
        }
        if (state.actions.hasMore) {
            var open by remember { mutableStateOf(false) }
            OutlinedButton(onClick = { open = true }) { Text(stringResource(R.string.templates_more_actions)) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                state.actions.more.forEach { template ->
                    DropdownMenuItem(text = { Text(template.name) }, onClick = { open = false; viewModel.run(template) })
                }
            }
        }
    }
}

/** TP-11: the message with "Undo" after a record was saved at once, and the hand-over to the treatment form. */
@Composable
private fun OutcomeMessage(outcome: QuickActionOutcome?, viewModel: QuickActionsViewModel, onOpenTreatmentForm: (UUID) -> Unit) {
    val snackbar = LocalSnackbarHostState.current
    val resources = LocalResources.current
    LaunchedEffect(outcome) {
        when (outcome) {
            null -> Unit
            is QuickActionOutcome.OpenTreatmentForm -> {
                viewModel.consumeOutcome()
                onOpenTreatmentForm(outcome.templateId)
            }
            is QuickActionOutcome.Saved -> {
                val result = snackbar?.showSnackbar(
                    message = resources.getString(R.string.templates_saved, outcome.templateName),
                    actionLabel = resources.getString(R.string.templates_undo),
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.undo(outcome.record) else viewModel.consumeOutcome()
            }
            is QuickActionOutcome.Failed -> {
                snackbar?.showSnackbar(resources.getString(R.string.templates_not_saved, outcome.templateName))
                viewModel.consumeOutcome()
            }
        }
    }
}
