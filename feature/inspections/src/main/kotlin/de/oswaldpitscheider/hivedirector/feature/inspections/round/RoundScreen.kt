package de.oswaldpitscheider.hivedirector.feature.inspections.round

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionEditViewModel
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionFields
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * A round through an apiary (WA-05–WA-07): a new inspection per colony with "Save and next" and "Skip", the position,
 * scanning to jump to a colony, and a summary at the end. Back ends the round.
 */
@Composable
internal fun RoundScreen(
    apiaryId: UUID,
    onScan: () -> Unit,
    onInspect: (colonyId: UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: RoundViewModel = hiltViewModel<RoundViewModel, RoundViewModel.Factory>(
        key = "round/$apiaryId",
        creationCallback = { it.create(apiaryId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val end = {
        viewModel.end()
        onClose()
    }
    BackHandler(onBack = end)
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.inspections_round_title, state.apiaryName.orEmpty()), onBack = end) {
                if (!state.finished) {
                    IconButton(onClick = onScan) {
                        Icon(painterResource(UiR.drawable.ic_qr_code_scanner), stringResource(R.string.inspections_round_scan))
                    }
                }
            }
        },
    ) { padding ->
        val current = state.current
        when {
            state.loading -> LoadingIndicator(Modifier.padding(padding))
            state.finished || current == null -> Summary(state, onInspect, onDone = end, modifier = Modifier.padding(padding))
            else -> Column(
                modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // A new form for every colony visited; the key changes when the round moves on. Everything that
                // remembers the form lives inside key(visit), so the next form never starts with the state "saved" of
                // the one before, which would move the round on a second time (#102).
                val visit = "round/$current/${state.inspected.size}/${state.skipped.size}"
                key(visit) {
                    val form = hiltViewModel<InspectionEditViewModel, InspectionEditViewModel.Factory>(
                        key = visit,
                        creationCallback = { it.create(current, null) },
                    )
                    val formState by form.state.collectAsStateWithLifecycle()
                    LaunchedEffect(formState.closed) { if (formState.closed) viewModel.saved() }
                    Text(
                        stringResource(R.string.inspections_round_position, state.position.first, state.position.second),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    InspectionFields(formState, form)
                    Button(onClick = form::save, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.inspections_round_save_next))
                    }
                }
                OutlinedButton(onClick = viewModel::skip, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.inspections_round_skip))
                }
            }
        }
    }
}

/** WA-07: what the round did; a skipped colony opens a new inspection. */
@Composable
private fun Summary(state: RoundState, onInspect: (UUID) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Text(
            stringResource(if (state.position.second == 0) R.string.inspections_round_empty else R.string.inspections_round_finished),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (state.inspected.isNotEmpty()) {
            Heading(stringResource(R.string.inspections_round_inspected, state.inspected.size))
            state.inspected.forEach { colony ->
                ListItem(headlineContent = { Text(colonyLabel(colony.name)) })
                HorizontalDivider()
            }
        }
        if (state.skipped.isNotEmpty()) {
            Heading(stringResource(R.string.inspections_round_skipped, state.skipped.size))
            state.skipped.forEach { colony ->
                ListItem(
                    headlineContent = { Text(colonyLabel(colony.name)) },
                    supportingContent = { Text(stringResource(R.string.inspections_round_inspect_now)) },
                    modifier = Modifier.clickable { onInspect(colony.id) },
                )
                HorizontalDivider()
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(R.string.inspections_round_done))
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
