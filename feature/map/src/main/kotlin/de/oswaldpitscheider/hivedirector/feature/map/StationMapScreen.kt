package de.oswaldpitscheider.hivedirector.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.model.map.StationMarker
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.oneDecimal
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.LocalSnackbarHostState
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import kotlinx.coroutines.launch

/** AM-13 to AM-17: the weather stations on a map, the apiaries among them for orientation. */
@Composable
internal fun StationMapScreen(
    onBack: () -> Unit,
    viewModel: StationMapViewModel,
    surface: @Composable (MapSurfaceArgs) -> Unit = FullMap,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.map_stations_title), onBack) }) { padding ->
        val snackbar = LocalSnackbarHostState.current
        val scope = rememberCoroutineScope()
        val removedText = stringResource(R.string.map_station_removed)
        val undoText = stringResource(R.string.map_station_undo)
        Column(Modifier.padding(padding).fillMaxSize()) {
            // The first view is fitted to the apiaries and stations, so the map waits for them.
            if (state.loading) {
                LoadingIndicator()
                return@Column
            }
            // The apiaries come first, so the stations are drawn above them.
            val places = state.apiaries.map { MapPin(it.position, it.name, kind = PinKind.APIARY_PLACE) }
            MapBox(
                frame = state.frame,
                args = MapSurfaceArgs(
                    styleJson = state.styleJson,
                    view = state.view,
                    pins = places + state.groups.map { it.pin() },
                    move = state.move,
                    onTap = viewModel::tapMap,
                    onPinTap = { viewModel.tapGroup(it - places.size) },
                    onZoom = viewModel::zoomed,
                ),
                surface = surface,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            state.selected?.let { station ->
                StationCard(
                    station,
                    onChoose = { viewModel.choose(station.code) },
                    // GD-08: a removed station can be put back from the message.
                    onRemove = {
                        viewModel.remove(station.code)
                        scope.launch {
                            val result = snackbar?.showSnackbar(removedText, actionLabel = undoText, duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) viewModel.undoRemove()
                        }
                    },
                )
            }
        }
    }
    if (state.frame.showNote) MapNoteDialog(onRead = viewModel::noteRead, onClose = onBack)
}

private fun MarkerGroup<StationMarker>.pin(): MapPin = when (this) {
    is MarkerGroup.Single -> MapPin(center, "", flagged, kind = PinKind.STATION)
    is MarkerGroup.Cluster -> MapPin(center, markers.size.toString(), flagged, cluster = true, kind = PinKind.STATION)
}

/** AM-15. */
@Composable
private fun StationCard(station: StationDetails, onChoose: () -> Unit, onRemove: () -> Unit) {
    val dates = rememberDateFormatter()
    Card(Modifier.fillMaxWidth().padding(8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(station.name, style = MaterialTheme.typography.titleMedium)
            station.kilometres?.let { Text(stringResource(R.string.map_station_distance, it)) }
            station.sum?.let { sum ->
                Text(stringResource(R.string.map_station_sum, station.year, oneDecimal(sum.sum)))
                sum.lastDay?.let { Text(stringResource(R.string.map_station_as_of, dates.format(it)), style = MaterialTheme.typography.bodySmall) }
            }
            if (station.chosen) {
                Text(stringResource(R.string.map_station_chosen))
                OutlinedButton(onClick = onRemove) { Text(stringResource(R.string.map_station_remove)) }
            } else {
                if (!station.canChoose) Text(stringResource(R.string.map_station_limit), style = MaterialTheme.typography.bodySmall)
                Button(onClick = onChoose, enabled = station.canChoose) { Text(stringResource(R.string.map_station_choose)) }
            }
        }
    }
}
