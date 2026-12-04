package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** QN-10, QN-12, QN-13: the colony or the queen to choose, the start date and what became of the queen who leaves. */
@Composable
internal fun QueenAssignScreen(
    colonyId: UUID?,
    queenId: UUID?,
    onClose: () -> Unit,
    viewModel: QueenAssignViewModel = hiltViewModel<QueenAssignViewModel, QueenAssignViewModel.Factory>(
        key = "queen-assign/$colonyId/$queenId",
        creationCallback = { it.create(colonyId, queenId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.queens_assign_title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val error = state.error?.let { stringResource(it.message()) }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!state.colonyFixed) {
                PickerField(
                    label = stringResource(R.string.queens_colony),
                    options = state.colonies.map<Pair<UUID, String>, Pair<UUID?, String>> { it },
                    selected = state.colonyId,
                    onSelect = { it?.let(viewModel::selectColony) },
                )
            }
            if (!state.queenFixed) {
                if (state.queens.isEmpty()) {
                    Text(stringResource(R.string.queens_no_queens), style = MaterialTheme.typography.bodyMedium)
                } else {
                    PickerField(
                        label = stringResource(R.string.queens_queen),
                        options = state.queens.map<QueenOption, Pair<UUID?, String>> { it.id to queenName(it) },
                        selected = state.queenId,
                        onSelect = { it?.let(viewModel::selectQueen) },
                    )
                }
            }
            DateField(label = stringResource(R.string.queens_from), date = state.from, error = null, onPick = viewModel::selectFrom, latest = state.today)
            // QN-13: the queen who leaves the colony is replaced unless the beekeeper says otherwise.
            state.previousQueen?.let { previous ->
                DropdownField(
                    label = stringResource(R.string.queens_previous, queenName(previous)),
                    options = listOf<Pair<QueenStatus?, String>>(null to stringResource(R.string.queens_status_keep)) +
                        QueenStatus.entries.filter { it != QueenStatus.ACTIVE }.map { it to stringResource(it.label()) },
                    selected = state.previousStatus,
                    onSelect = viewModel::selectPreviousStatus,
                )
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            FormActions(onSave = viewModel::save)
        }
    }
}
