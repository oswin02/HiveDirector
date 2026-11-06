package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.kilograms
import java.util.UUID

/** HV-21: "Not extracted yet": the removals in no extraction, by apiary; a tap opens the removal (HV-19). */
@Composable
internal fun OpenRemovalsScreen(onOpen: (colonyId: UUID, id: UUID) -> Unit, onBack: () -> Unit, viewModel: OpenRemovalsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.harvest_not_extracted), onBack = onBack) }) { padding ->
        when {
            state.loading -> LoadingIndicator(Modifier.padding(padding))
            state.groups.isEmpty() -> EmptyMessage(stringResource(R.string.harvest_not_extracted_empty), Modifier.padding(padding))
            else -> {
                val dates = rememberDateFormatter()
                LazyColumn(Modifier.padding(padding)) {
                    state.groups.forEach { group ->
                        item(key = "apiary/${group.apiaryName}") {
                            Text(
                                group.apiaryName ?: stringResource(R.string.harvest_apiary_none),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                            )
                        }
                        items(group.removals, key = { it.id }) { row ->
                            ListItem(
                                headlineContent = { Text(colonyLabel(row.colonyName)) },
                                supportingContent = {
                                    Text(
                                        listOfNotNull(
                                            dates.format(row.date),
                                            row.combs?.let { pluralStringResource(R.plurals.harvest_removal_combs_count, it, it) },
                                            row.honeyType,
                                        ).joinToString(" · "),
                                    )
                                },
                                trailingContent = {
                                    row.amount?.let { Text(if (row.amountEntered) kilograms(it) else stringResource(R.string.harvest_removal_estimate, kilograms(it))) }
                                },
                                modifier = Modifier.clickable { onOpen(row.colonyId, row.id) },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
