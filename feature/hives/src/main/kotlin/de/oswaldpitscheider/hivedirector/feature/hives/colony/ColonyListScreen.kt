package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Start screen of the Colonies tab: colonies grouped by apiary, filtered by status. */
@Composable
internal fun ColonyListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: ColonyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.hives_colonies)) {
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_colony_add))
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.filter == ColonyFilter.ACTIVE,
                    onClick = { viewModel.setFilter(ColonyFilter.ACTIVE) },
                    label = { Text(stringResource(R.string.hives_filter_active)) },
                )
                FilterChip(
                    selected = state.filter == ColonyFilter.ALL,
                    onClick = { viewModel.setFilter(ColonyFilter.ALL) },
                    label = { Text(stringResource(R.string.hives_filter_all)) },
                )
            }
            StateContent(
                state = state.content,
                empty = { EmptyMessage(stringResource(R.string.hives_colonies_empty)) },
            ) { groups ->
                LazyColumn {
                    groups.forEach { group ->
                        item(key = group.apiaryName ?: "") {
                            Text(
                                group.apiaryName ?: stringResource(R.string.hives_group_no_apiary),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(group.colonies, key = { it.id }) { colony -> ColonyRow(colony) { onOpen(colony.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColonyRow(colony: ColonyListItem, onClick: () -> Unit) {
    val hive = colony.hiveName ?: stringResource(R.string.hives_colony_no_hive)
    val status = stringResource(colony.status.label())
    ListItem(
        headlineContent = { Text(colony.name) },
        supportingContent = { Text(if (colony.status == ColonyStatus.ACTIVE) hive else "$hive · $status") },
        trailingContent = colony.queenColour?.let { { QueenDot(it) } },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}
