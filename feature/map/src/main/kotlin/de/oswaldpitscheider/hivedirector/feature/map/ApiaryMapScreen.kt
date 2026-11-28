package de.oswaldpitscheider.hivedirector.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.map.ApiaryMarker
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** AM-04 to AM-06: all apiaries on one map; those without a position are listed below it. */
@Composable
internal fun ApiaryMapScreen(
    onBack: () -> Unit,
    onOpenColonies: (UUID) -> Unit,
    /** AL-10; read inside the screen, so that a missing map app is said on this screen. */
    rememberNavigate: @Composable () -> (String) -> Unit,
    viewModel: ApiaryMapViewModel,
    surface: @Composable (MapSurfaceArgs) -> Unit = FullMap,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.map_title), onBack) }) { padding ->
        val navigate = rememberNavigate()
        Column(Modifier.padding(padding).fillMaxSize()) {
            // The first view is fitted to the markers, so the map waits for them.
            if (state.loading) {
                LoadingIndicator()
                return@Column
            }
            MapBox(
                frame = state.frame,
                args = MapSurfaceArgs(
                    styleJson = state.styleJson,
                    view = state.view,
                    pins = state.groups.map { it.pin() },
                    move = state.move,
                    onTap = viewModel::tapMap,
                    onPinTap = viewModel::tapGroup,
                    onZoom = viewModel::zoomed,
                ),
                surface = surface,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            state.selected?.let { ApiaryCard(it, onOpenColonies = { onOpenColonies(it.marker.id) }, onNavigate = { navigate(it.navigateLink) }) }
            if (state.unplaced.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.map_unplaced), style = MaterialTheme.typography.titleMedium)
                    state.unplaced.forEach { Text(it) }
                }
            }
        }
    }
    if (state.frame.showNote) MapNoteDialog(onRead = viewModel::noteRead, onClose = onBack)
}

@Composable
private fun MarkerGroup<ApiaryMarker>.pin(): MapPin = when (this) {
    is MarkerGroup.Single -> MapPin(center, marker.label(), flagged)
    is MarkerGroup.Cluster -> MapPin(center, markers.size.toString(), flagged, cluster = true)
}

/** AM-06. */
@Composable
internal fun ApiaryCard(selected: SelectedApiary, onOpenColonies: () -> Unit, onNavigate: () -> Unit) {
    val marker = selected.marker
    Card(Modifier.fillMaxWidth().padding(8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(marker.name, style = MaterialTheme.typography.titleMedium)
            Text(pluralStringResource(R.plurals.map_colonies, marker.activeColonies, marker.activeColonies))
            if (marker.overdueInspections > 0) {
                Text(pluralStringResource(R.plurals.map_overdue, marker.overdueInspections, marker.overdueInspections))
            }
            if (marker.openTasks > 0) Text(pluralStringResource(R.plurals.map_tasks, marker.openTasks, marker.openTasks))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenColonies) { Text(stringResource(R.string.map_open_colonies)) }
                OutlinedButton(onClick = onNavigate) { Text(stringResource(R.string.map_navigate)) }
            }
        }
    }
}
