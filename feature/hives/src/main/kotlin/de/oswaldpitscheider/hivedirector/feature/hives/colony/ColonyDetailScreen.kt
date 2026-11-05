package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteChip
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import de.oswaldpitscheider.hivedirector.core.ui.component.QueenBadge
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.placementPeriod
import java.util.UUID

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
    onShowHistory: () -> Unit,
    onClose: () -> Unit,
    viewModel: ColonyDetailViewModel = hiltViewModel<ColonyDetailViewModel, ColonyDetailViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = (state.content as? ScreenState.Content)?.value?.name.orEmpty()
    ReadableScaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        StateContent(state.content, Modifier.padding(padding)) { colony ->
            ColonyDetailContent(
                colony,
                notices = notices,
                sections = sections,
                onOpenHive = onOpenHive,
                onMove = onMove,
                onEdit = onEdit,
                onShowHistory = onShowHistory,
                onDelete = viewModel::requestDelete,
            )
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_colony_delete_title),
            text = stringResource(R.string.hives_colony_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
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
    onShowHistory: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ColonyHeader(colony)
        notices()
        val facts = buildList {
            add(Fact(stringResource(R.string.hives_colony_hive), colony.hiveName ?: stringResource(R.string.hives_colony_no_hive), colony.hiveId?.let { id -> { onOpenHive(id) } }, UiR.drawable.ic_hive))
            colony.queenYear?.let { year ->
                val colour = colony.queenColour
                add(Fact(stringResource(R.string.hives_colony_queen), if (colour == null) "$year" else "$year · ${stringResource(colour.label())}"))
            }
            colony.queenMarked?.let {
                add(Fact(stringResource(R.string.hives_colony_queen_marked), stringResource(if (it) UiR.string.core_ui_yes else UiR.string.core_ui_no)))
            }
            colony.origin?.let { add(Fact(stringResource(R.string.hives_colony_origin), stringResource(it.label()))) }
            add(Fact(stringResource(R.string.hives_colony_interval), colony.inspectionIntervalDays?.toString() ?: stringResource(R.string.hives_colony_interval_default)))
        }
        // LF-08: the short facts in two columns; long texts below them over the full width.
        facts.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth()) {
                pair.forEach { fact -> FactItem(fact.label, fact.value, modifier = Modifier.weight(1f), onClick = fact.onClick, icon = fact.icon) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        colony.originNotes?.let { FactItem(stringResource(R.string.hives_colony_origin_notes), it) }
        colony.queenNotes?.let { FactItem(stringResource(R.string.hives_colony_queen_notes), it) }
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
        if (colony.morePlacements) ShowAllButton(onShowHistory)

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

private data class Fact(val label: String, val value: String, val onClick: (() -> Unit)? = null, val icon: Int? = null)

/** LF-08: queen badge, name, hive and apiary, and the status as a chip. */
@Composable
private fun ColonyHeader(colony: ColonyDetail) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            QueenBadge(colony.queenYear, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(colonyLabel(colony.name), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                val place = listOfNotNull(colony.hiveName ?: stringResource(R.string.hives_colony_no_hive), colony.apiaryName).joinToString(" · ")
                Text(place, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(8.dp))
            NoteChip(stringResource(colony.status.label()), if (colony.status == ColonyStatus.ACTIVE) NoteTone.NEUTRAL else NoteTone.ERROR)
        }
    }
}
