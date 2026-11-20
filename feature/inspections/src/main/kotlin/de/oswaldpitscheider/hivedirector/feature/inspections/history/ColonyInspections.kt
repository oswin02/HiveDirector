package de.oswaldpitscheider.hivedirector.feature.inspections.history

import de.oswaldpitscheider.hivedirector.feature.inspections.edit.combSummary
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText
import androidx.compose.foundation.layout.padding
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
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import java.util.UUID

/** IN-12, HM-44: the next inspection due, among the actions of the colony detail; nothing while none is due. */
@Composable
fun ColonyNextInspection(colonyId: UUID, viewModel: ColonyInspectionsViewModel = colonyInspections(colonyId)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val due = state.nextDue ?: return
    val text = rememberDateFormatter().format(due)
    FactItem(
        label = stringResource(R.string.inspections_next_due),
        value = if (state.overdue) stringResource(R.string.inspections_overdue, text) else text,
    )
}

/**
 * BT-04, BT-05: the traits of the year on the colony detail, with the hint while there are fewer recordings than the
 * guide asks for; nothing without any.
 */
@Composable
fun ColonyTraits(colonyId: UUID, viewModel: ColonyInspectionsViewModel = colonyInspections(colonyId)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val traits = state.traits ?: return
    Column {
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
}

@Composable
private fun colonyInspections(colonyId: UUID): ColonyInspectionsViewModel =
    hiltViewModel<ColonyInspectionsViewModel, ColonyInspectionsViewModel.Factory>(key = "inspections/$colonyId", creationCallback = { it.create(colonyId) })

/**
 * HM-42, HM-45: an inspection in the colony history and under "Recent", with its kind, date, apiary and person (WA-14,
 * WA-02) and key values; tapping opens it.
 */
@Composable
fun InspectionHistoryRow(inspection: Inspection, onOpen: (UUID) -> Unit) {
    val state by colonyInspections(inspection.colonyId).state.collectAsStateWithLifecycle()
    InspectionHistoryRowContent(state.rowsById[inspection.meta.id] ?: inspection.toRow(personName = null, apiaryName = null), onOpen)
}

/** PH-05: the row with the number of photos of the inspection. */
@Composable
internal fun InspectionHistoryRowContent(row: InspectionRow, onOpen: (UUID) -> Unit) {
    val summary = summary(row)
    ListItem(
        overlineContent = { Text(stringResource(R.string.inspections_kind)) },
        headlineContent = { Text(listOfNotNull(rememberDateFormatter().format(row.date), row.apiaryName, row.personName).joinToString(" · ")) },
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
