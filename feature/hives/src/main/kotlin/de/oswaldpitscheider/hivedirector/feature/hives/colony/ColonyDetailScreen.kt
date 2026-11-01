package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.placementPeriod
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * [notices] and [sections] are parts of other features: notices such as an active withdrawal period at the top,
 * sections such as inspections and treatments below the colony's facts.
 */
@Composable
internal fun ColonyDetailScreen(
    id: UUID,
    notices: @Composable () -> Unit,
    sections: @Composable () -> Unit,
    onOpenHive: (UUID) -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    viewModel: ColonyDetailViewModel = hiltViewModel<ColonyDetailViewModel, ColonyDetailViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = (state.content as? ScreenState.Content)?.value?.name.orEmpty()
    Scaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        StateContent(state.content, Modifier.padding(padding)) { colony ->
            ColonyDetailContent(colony, notices = notices, sections = sections, onOpenHive = onOpenHive, onMove = onMove, onEdit = onEdit, onDelete = viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.hives_colony_delete_title)) },
            text = { Text(stringResource(R.string.hives_colony_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}

@Composable
private fun ColonyDetailContent(
    colony: ColonyDetail,
    notices: @Composable () -> Unit,
    sections: @Composable () -> Unit,
    onOpenHive: (UUID) -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        notices()
        FactItem(stringResource(R.string.hives_colony_status), stringResource(colony.status.label()))
        FactItem(
            label = stringResource(R.string.hives_colony_hive),
            value = colony.hiveName ?: stringResource(R.string.hives_colony_no_hive),
            onClick = colony.hiveId?.let { id -> { onOpenHive(id) } },
        )
        colony.queenYear?.let { year ->
            val colour = colony.queenColour
            FactItem(
                label = stringResource(R.string.hives_colony_queen),
                value = if (colour == null) "$year" else "$year · ${stringResource(colour.label())}",
                trailing = colour?.let { { QueenDot(it) } },
            )
        }
        colony.queenMarked?.let {
            FactItem(stringResource(R.string.hives_colony_queen_marked), stringResource(if (it) UiR.string.core_ui_yes else UiR.string.core_ui_no))
        }
        colony.queenNotes?.let { FactItem(stringResource(R.string.hives_colony_queen_notes), it) }
        colony.origin?.let { origin ->
            val notes = colony.originNotes?.let { " · $it" }.orEmpty()
            FactItem(stringResource(R.string.hives_colony_origin), stringResource(origin.label()) + notes)
        }
        FactItem(
            stringResource(R.string.hives_colony_interval),
            colony.inspectionIntervalDays?.toString() ?: stringResource(R.string.hives_colony_interval_default),
        )
        colony.notes?.let { FactItem(stringResource(R.string.hives_colony_notes), it) }

        sections()

        if (colony.history.isNotEmpty()) {
            Text(
                stringResource(R.string.hives_colony_history),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        colony.history.forEach { row ->
            val period = placementPeriod(row.from, row.to)
            ListItem(
                headlineContent = { Text(row.hiveName ?: stringResource(R.string.hives_deleted_hive)) },
                supportingContent = { Text(period) },
            )
            HorizontalDivider()
        }

        // HM-37: only active colonies can be placed in a hive.
        if (colony.status == ColonyStatus.ACTIVE) {
            Button(onClick = onMove, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(stringResource(if (colony.hiveId == null) R.string.hives_place else R.string.hives_move))
            }
        }
        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(UiR.string.core_ui_edit))
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(UiR.string.core_ui_delete))
        }
    }
}
