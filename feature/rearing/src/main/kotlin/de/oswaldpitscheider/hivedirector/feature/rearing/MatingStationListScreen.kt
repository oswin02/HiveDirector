package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** RS-23: the mating stations by name; "+" adds one. */
@Composable
internal fun MatingStationListScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    viewModel: MatingStationListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.rearing_stations_title), onBack = onBack) { AddAction(stringResource(R.string.rearing_stations_add), onAdd) }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(Modifier.padding(padding)) {
            if (state.stations.isEmpty()) EmptyMessage(stringResource(R.string.rearing_stations_none))
            LazyColumn {
                items(state.stations, key = { it.meta.id }) { station ->
                    ListItem(
                        headlineContent = { Text(station.name) },
                        supportingContent = { RowDetails(station) },
                        modifier = Modifier.clickable { onOpen(station.meta.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** Number, drone colony and season, as far as they are entered. */
@Composable
private fun RowDetails(station: MatingStation) {
    val value = R.string.rearing_row_value
    Column {
        station.number?.let { Text(stringResource(value, stringResource(R.string.rearing_station_number), it)) }
        station.droneColony?.let { Text(stringResource(value, stringResource(R.string.rearing_station_drone_colony), it)) }
        seasonText(station.seasonStart, station.seasonEnd)?.let { Text(stringResource(value, stringResource(R.string.rearing_station_season), it)) }
    }
}
