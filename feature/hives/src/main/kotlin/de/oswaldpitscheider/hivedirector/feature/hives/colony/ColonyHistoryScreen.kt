package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.placementPeriod
import java.util.UUID

/** HM-42, ADR 0046: the rows of the colony history that belong to other features, filled by `:app`. */
class ColonyHistoryRows(
    val inspection: @Composable (Inspection) -> Unit,
    val treatment: @Composable (Treatment) -> Unit,
    val harvest: @Composable (HarvestEntry, HarvestBatch) -> Unit,
    /** HV-12: a honey removal of the colony. */
    val removal: @Composable (HarvestRemoval) -> Unit,
    /** CB-06: combs and boxes given and taken. */
    val combChange: @Composable (CombChange) -> Unit,
    /** FD-09: a feeding. */
    val feeding: @Composable (Feeding) -> Unit,
)

/** HM-42: all records of the colony, newest first, with a heading per year; a list that builds only its visible rows. */
@Composable
internal fun ColonyHistoryScreen(
    colonyId: UUID,
    rows: ColonyHistoryRows,
    onClose: () -> Unit,
    viewModel: ColonyHistoryViewModel = hiltViewModel<ColonyHistoryViewModel, ColonyHistoryViewModel.Factory>(
        key = "history/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.hives_colony_full_history), onBack = onClose) }) { padding ->
        when {
            state.loading -> LoadingIndicator(Modifier.padding(padding))
            state.years.isEmpty() -> EmptyMessage(stringResource(R.string.hives_colony_full_history_empty), Modifier.padding(padding))
            else -> LazyColumn(Modifier.padding(padding)) {
                state.years.forEach { year ->
                    stickyHeader(key = year.year) {
                        Text(
                            year.year.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(year.entries) { entry ->
                        ColonyHistoryEntryRow(entry, rows)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** HM-42, HM-45: one entry of the colony history, drawn by the slot of its feature or, for a placement, here. */
@Composable
internal fun ColonyHistoryEntryRow(entry: ColonyHistoryEntry, rows: ColonyHistoryRows) {
    when (entry) {
        is ColonyHistoryEntry.OfInspection -> rows.inspection(entry.inspection)
        is ColonyHistoryEntry.OfTreatment -> rows.treatment(entry.treatment)
        is ColonyHistoryEntry.OfHarvest -> rows.harvest(entry.entry, entry.batch)
        is ColonyHistoryEntry.OfRemoval -> rows.removal(entry.removal)
        is ColonyHistoryEntry.OfCombChange -> rows.combChange(entry.change)
        is ColonyHistoryEntry.OfFeeding -> rows.feeding(entry.feeding)
        is ColonyHistoryEntry.OfPlacement -> ListItem(
            overlineContent = { Text(stringResource(R.string.hives_placement_kind)) },
            headlineContent = { Text(entry.hiveName ?: stringResource(R.string.hives_deleted_hive)) },
            supportingContent = { Text(placementPeriod(entry.from, entry.to)) },
        )
    }
}

/** HM-45: the latest entries of the colony history with "Show all", on the colony detail. */
@Composable
internal fun ColonyRecent(
    colonyId: UUID,
    rows: ColonyHistoryRows,
    onShowAll: () -> Unit,
    viewModel: ColonyHistoryViewModel = hiltViewModel<ColonyHistoryViewModel, ColonyHistoryViewModel.Factory>(
        key = "history/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    Text(stringResource(R.string.hives_colony_recent), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
    if (state.recent.isEmpty()) {
        Text(
            stringResource(R.string.hives_colony_recent_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    state.recent.forEach { entry ->
        ColonyHistoryEntryRow(entry, rows)
        HorizontalDivider()
    }
    if (state.moreRecent) ShowAllButton(onShowAll)
}
