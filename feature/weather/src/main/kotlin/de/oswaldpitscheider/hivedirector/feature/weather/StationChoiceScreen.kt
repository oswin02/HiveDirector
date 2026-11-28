package de.oswaldpitscheider.hivedirector.feature.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.component.HintRow
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.ZoneId

/**
 * GD-07 to GD-09: the stations to choose from, searchable, the nearest ones to the apiaries first. "Map" opens them on a
 * map (AM-13), once there is a list.
 */
@Composable
internal fun StationChoiceScreen(
    onBack: () -> Unit,
    onOpenMap: () -> Unit,
    viewModel: StationChoiceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dates = rememberDateFormatter()
    ReadableScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.weather_stations_title),
                onBack = onBack,
                actions = {
                    if (state.stations.isNotEmpty() || state.query.isNotEmpty()) {
                        IconButton(onClick = onOpenMap) {
                            Icon(painterResource(UiR.drawable.ic_map), contentDescription = stringResource(R.string.weather_map))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.loading) {
                LoadingIndicator()
                return@Column
            }
            val note = state.note
            when (note) {
                ListNote.NoConnectionNoList, ListNote.FailedNoList -> {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyMessage(stringResource(if (note == ListNote.NoConnectionNoList) R.string.weather_list_no_connection else R.string.weather_list_failed))
                        TextButton(onClick = viewModel::reload) { Text(stringResource(R.string.weather_try_again)) }
                    }
                    return@Column
                }
                is ListNote.OldList -> HintRow(
                    text = note.fetchedAt?.let { stringResource(R.string.weather_list_old, dates.format(it.atZone(ZoneId.systemDefault()).toLocalDate())) }
                        ?: stringResource(R.string.weather_list_old_unknown),
                    action = stringResource(R.string.weather_try_again),
                    onAction = viewModel::reload,
                )
                ListNote.None -> Unit
            }
            SearchField(state.query, viewModel::search, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (state.atLimit) {
                Text(
                    stringResource(R.string.weather_limit),
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(Modifier.fillMaxSize()) {
                if (state.near.isNotEmpty()) {
                    item(key = "near") {
                        Text(
                            stringResource(R.string.weather_near),
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                state.near.forEach { near ->
                    item(key = "near-" + near.apiaryName) {
                        Text(
                            near.apiaryName,
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(near.stations, key = { "near-${near.apiaryName}-${it.code}" }) { row -> StationRowView(row, state.atLimit) { viewModel.choose(row.code) } }
                }
                if (state.near.isNotEmpty()) {
                    item(key = "all") {
                        Text(
                            stringResource(R.string.weather_all_stations),
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                items(state.stations, key = { it.code }) { row -> StationRowView(row, state.atLimit) { viewModel.choose(row.code) } }
            }
        }
    }
}

@Composable
private fun StationRowView(row: StationRow, atLimit: Boolean, onChoose: () -> Unit) {
    ListItem(
        headlineContent = { Text(row.name) },
        supportingContent = row.kilometres?.let { { Text(stringResource(R.string.weather_distance, it)) } },
        trailingContent = if (row.chosen) {
            { Icon(painterResource(UiR.drawable.ic_check), contentDescription = stringResource(R.string.weather_chosen)) }
        } else {
            null
        },
        modifier = Modifier.clickable(enabled = !row.chosen && !atLimit, onClick = onChoose),
    )
    HorizontalDivider()
}
