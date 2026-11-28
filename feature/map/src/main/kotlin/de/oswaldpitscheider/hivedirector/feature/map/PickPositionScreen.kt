package de.oswaldpitscheider.hivedirector.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** AM-01 to AM-03: the apiary is placed by a tap. */
@Composable
internal fun PickPositionScreen(
    onClose: () -> Unit,
    viewModel: PickPositionViewModel,
    surface: @Composable (MapSurfaceArgs) -> Unit = FullMap,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.map_pick_title), onClose) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            MapBox(
                frame = state.frame,
                args = MapSurfaceArgs(
                    styleJson = state.styleJson,
                    view = MapView.Camera(state.camera),
                    pins = listOfNotNull(state.marker?.let { MapPin(it, "") }),
                    onTap = viewModel::tap,
                    // A tap on the marker itself leaves it where it is.
                ),
                surface = surface,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(state.markerText ?: stringResource(R.string.map_pick_hint))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.use()
                            onClose()
                        },
                        enabled = state.marker != null,
                    ) { Text(stringResource(R.string.map_use_position)) }
                    OutlinedButton(onClick = onClose) { Text(stringResource(UiR.string.core_ui_cancel)) }
                }
            }
        }
    }
    if (state.showNote) MapNoteDialog(onRead = viewModel::noteRead, onClose = onClose)
}
