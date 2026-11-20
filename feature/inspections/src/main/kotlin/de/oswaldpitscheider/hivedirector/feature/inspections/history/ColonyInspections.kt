package de.oswaldpitscheider.hivedirector.feature.inspections.history

import de.oswaldpitscheider.hivedirector.feature.inspections.edit.combSummary
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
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
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import java.util.UUID

/**
 * Next inspection due date, the action to record one, and the latest inspections (IN-10, IN-12, HM-41); [onShowAll]
 * opens the colony history. Shown on the colony detail. [actions] are more buttons of another feature below "Record
 * inspection", the quick actions (TP-10).
 */
@Composable
fun ColonyInspections(
    colonyId: UUID,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onShowAll: () -> Unit,
    actions: @Composable () -> Unit = {},
    viewModel: ColonyInspectionsViewModel = hiltViewModel<ColonyInspectionsViewModel, ColonyInspectionsViewModel.Factory>(
        key = "inspections/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    val dates = rememberDateFormatter()
    Column {
        state.nextDue?.let { due ->
            val text = dates.format(due)
            FactItem(
                label = stringResource(R.string.inspections_next_due),
                value = if (state.overdue) stringResource(R.string.inspections_overdue, text) else text,
            )
        }
        // BT-04, BT-05: the traits of the year, with the hint while there are fewer recordings than the guide asks for.
        state.traits?.let { traits ->
            Text(
                stringResource(R.string.inspections_traits_title, traits.year),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            val parts = listOfNotNull(
                traits.gentleness?.let { stringResource(R.string.inspections_traits_gentleness, it) },
                traits.calmness?.let { stringResource(R.string.inspections_traits_calmness, it) },
                traits.swarmTendency?.let { stringResource(R.string.inspections_traits_swarm, scoreText(it.halves)) },
                stringResource(R.string.inspections_traits_recordings, traits.recordings),
            )
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            if (traits.belowGuide) {
                Text(stringResource(R.string.inspections_traits_guide), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            stringResource(R.string.inspections_history),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(R.string.inspections_add))
        }
        actions()
        if (state.rows.isEmpty()) {
            Text(
                stringResource(R.string.inspections_history_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.rows.forEach { row ->
            val summary = summary(row)
            ListItem(
                // WA-02: who inspected, next to the date.
                headlineContent = { Text(listOfNotNull(dates.format(row.date), row.apiaryName, row.personName).joinToString(" · ")) },
                supportingContent = summary.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                modifier = Modifier.clickable { onOpen(row.id) },
            )
            HorizontalDivider()
        }
        if (state.more) ShowAllButton(onShowAll)
    }
}

/** HM-42: an inspection in the colony history, with its kind, date and key values; tapping opens it. */
@Composable
fun InspectionHistoryRow(inspection: Inspection, onOpen: (UUID) -> Unit, counts: PhotoCountsViewModel = hiltViewModel()) {
    val photoCounts by counts.counts.collectAsStateWithLifecycle()
    InspectionHistoryRowContent(inspection, photoCounts[inspection.meta.id] ?: 0, onOpen)
}

/** PH-05: the row with the number of photos of the inspection. */
@Composable
internal fun InspectionHistoryRowContent(inspection: Inspection, photoCount: Int, onOpen: (UUID) -> Unit) {
    val row = inspection.toRow(personName = null, apiaryName = null, photoCount = photoCount)
    val summary = summary(row)
    ListItem(
        overlineContent = { Text(stringResource(R.string.inspections_kind)) },
        headlineContent = { Text(rememberDateFormatter().format(row.date)) },
        supportingContent = summary.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
        modifier = Modifier.clickable { onOpen(row.id) },
    )
}

/** IN-10: the key values that were assessed, e.g. "Strength 4 · 6 brood frames · Queen seen". */
@Composable
private fun summary(row: InspectionRow): String = listOfNotNull(
    row.strength?.let { stringResource(R.string.inspections_summary_strength, it) },
    row.broodFrames?.let { pluralStringResource(R.plurals.inspections_summary_brood_frames, it, it) },
    when (row.queenSeen) {
        true -> stringResource(R.string.inspections_queen_seen)
        false -> stringResource(R.string.inspections_summary_queen_not_seen)
        null -> null
    },
    row.queenCells?.takeIf { it != QueenCells.NONE }?.let { stringResource(it.label()) },
    row.queenlessSuspected?.takeIf { it }?.let { stringResource(R.string.inspections_summary_queenless) },
    row.foodStores?.let { stringResource(R.string.inspections_summary_food, it) },
    // IN-15
    combSummary(row.combChanges),
    // PH-05
    row.photoCount.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.inspections_summary_photos, it, it) },
).joinToString(" · ")
