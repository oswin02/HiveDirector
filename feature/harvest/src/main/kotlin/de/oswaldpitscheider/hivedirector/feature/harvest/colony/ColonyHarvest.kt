package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import java.util.UUID

/**
 * The colony's harvest of this and last year per batch and per year (HV-07, HM-41); nothing while it has none.
 * [onShowAll] opens the colony history for older harvest. Shown on the colony detail.
 */
@Composable
fun ColonyHarvest(
    colonyId: UUID,
    onOpenBatch: (UUID) -> Unit,
    onShowAll: () -> Unit,
    viewModel: ColonyHarvestViewModel = hiltViewModel<ColonyHarvestViewModel, ColonyHarvestViewModel.Factory>(
        key = "harvest/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.batches.isEmpty() && !state.more) return
    val dates = rememberDateFormatter()
    Column {
        Text(
            stringResource(R.string.harvest_colony_section),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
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
