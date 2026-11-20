package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import java.util.UUID

/**
 * HM-44, HV-12, HV-18: the button "Removal" among the actions of the colony detail; nothing for a hive type that
 * forbids removals.
 */
@Composable
fun RecordRemovalButton(
    colonyId: UUID,
    onRecord: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    viewModel: ColonyHarvestViewModel = colonyHarvest(colonyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading || !state.canRecord) return
    OutlinedButton(onClick = onRecord, modifier = modifier, contentPadding = contentPadding) {
        Text(stringResource(R.string.harvest_colony_action_removal), maxLines = 1)
    }
}

/**
 * The colony's latest removals and its harvest of this and last year per batch and per year (HV-07, HV-12, HM-41);
 * nothing while it has none. [onShowAll] opens the colony history for older harvest. Shown on the colony detail.
 */
@Composable
fun ColonyHarvest(
    colonyId: UUID,
    onOpenRemoval: (UUID) -> Unit,
    onOpenBatch: (UUID) -> Unit,
    onShowAll: () -> Unit,
    viewModel: ColonyHarvestViewModel = colonyHarvest(colonyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading || (state.batches.isEmpty() && state.removals.isEmpty() && !state.more)) return
    val dates = rememberDateFormatter()
    Column {
        Text(
            stringResource(R.string.harvest_colony_section),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        state.removals.forEach { row ->
            RemovalListItem(row, dates.format(row.date), Modifier.clickable { onOpenRemoval(row.id) })
            HorizontalDivider()
        }
        state.years.forEach { FactItem(stringResource(R.string.harvest_colony_year, it.year), kilograms(it.amount)) }
        state.batches.forEach { row ->
            ListItem(
                headlineContent = { Text(row.code) },
                supportingContent = { Text(listOfNotNull(dates.format(row.date), row.apiaryName).joinToString(" · ")) },
                trailingContent = { Text(kilograms(row.amount)) },
                modifier = Modifier.clickable { onOpenBatch(row.batchId) },
            )
            HorizontalDivider()
        }
        if (state.more) ShowAllButton(onShowAll)
    }
}

/** HM-42: a harvest entry in the colony history, with its kind, the batch date and code and the amount. */
@Composable
fun HarvestHistoryRow(entry: HarvestEntry, batch: HarvestBatch) {
    ListItem(
        overlineContent = { Text(stringResource(R.string.harvest_kind)) },
        headlineContent = { Text(rememberDateFormatter().format(batch.date)) },
        supportingContent = { Text(batch.code) },
        trailingContent = { Text(kilograms(entry.amount)) },
    )
}

/** HV-12: date, person (HV-25), combs and honey type, the estimate as "about … kg", and whether the honey was extracted already. */
@Composable
private fun RemovalListItem(row: RemovalRow, date: String, modifier: Modifier) {
    ListItem(
        overlineContent = { Text(stringResource(R.string.harvest_removal_new)) },
        headlineContent = { Text(removalSummary(row)) },
        supportingContent = {
            Text(
                listOfNotNull(
                    date,
                    row.personName,
                    row.honeyType,
                    row.batchCode ?: stringResource(if (row.extracted) R.string.harvest_removal_extracted else R.string.harvest_removal_not_extracted),
                ).joinToString(" · "),
            )
        },
        trailingContent = { removalAmount(row)?.let { Text(it) } },
        modifier = modifier,
    )
}

@Composable
private fun removalSummary(row: RemovalRow): String =
    row.combs?.let { pluralStringResource(R.plurals.harvest_removal_combs_count, it, it) } ?: stringResource(R.string.harvest_removal_new)

/** The amount of a removal: the estimate as "about … kg", an amount entered as it is; null while there is none. */
@Composable
private fun removalAmount(row: RemovalRow): String? = row.amount?.let { amount ->
    if (row.amountEntered) kilograms(amount) else stringResource(R.string.harvest_removal_estimate, kilograms(amount))
}

/** HV-12: a honey removal in the colony history (HM-42). */
@Composable
fun HarvestRemovalHistoryRow(removal: HarvestRemoval, onOpen: () -> Unit) {
    val row = RemovalRow(removal.meta.id, removal.date, removal.combs, removal.amount, removal.amountEntered, removal.honeyType, removal.extractionId != null)
    ListItem(
        overlineContent = { Text(stringResource(R.string.harvest_removal_new)) },
        headlineContent = { Text(rememberDateFormatter().format(removal.date)) },
        supportingContent = { Text(listOfNotNull(removalSummary(row), removal.honeyType).joinToString(" · ")) },
        trailingContent = { removalAmount(row)?.let { Text(it) } },
        modifier = Modifier.clickable(onClick = onOpen),
    )
}

@Composable
private fun colonyHarvest(colonyId: UUID): ColonyHarvestViewModel =
    hiltViewModel<ColonyHarvestViewModel, ColonyHarvestViewModel.Factory>(key = "harvest/$colonyId", creationCallback = { it.create(colonyId) })
