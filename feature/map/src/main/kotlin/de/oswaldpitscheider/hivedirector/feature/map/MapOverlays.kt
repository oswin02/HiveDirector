package de.oswaldpitscheider.hivedirector.feature.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

private const val COPYRIGHT_PAGE = "https://www.openstreetmap.org/copyright"

/** AM-07: visible on every map. */
@Composable
internal fun MapAttribution(modifier: Modifier = Modifier) {
    val uris = LocalUriHandler.current
    Surface(modifier, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
        Text(
            stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.clickable { uris.openUri(COPYRIGHT_PAGE) }.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

/** AM-10: the markers stay, the images are missing. */
@Composable
internal fun MapUnavailableBanner(modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(stringResource(R.string.map_unavailable), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
    }
}

/** AM-11: shown before the first map of a tile server loads. */
@Composable
internal fun MapNoteDialog(onRead: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.map_note_title)) },
        text = { Text(stringResource(R.string.map_note_text)) },
        confirmButton = { TextButton(onClick = onRead) { Text(stringResource(R.string.map_note_ok)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/**
 * The map with what lies on it: the banner, the buttons "+" and "−" (AM-03) and the attribution. [args] gets the number
 * of zoom steps tapped.
 */
@Composable
internal fun MapBox(
    frame: MapFrame,
    args: MapSurfaceArgs,
    surface: @Composable (MapSurfaceArgs) -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    var zoomSteps by remember { mutableIntStateOf(0) }
    Box(modifier) {
        if (frame.showSurface) surface(args.copy(zoomSteps = zoomSteps))
        if (frame.tiles == TileState.UNAVAILABLE) MapUnavailableBanner(Modifier.align(Alignment.TopCenter))
        Column(Modifier.align(Alignment.CenterEnd).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ZoomButton("+", stringResource(R.string.map_zoom_in)) { zoomSteps++ }
            ZoomButton("−", stringResource(R.string.map_zoom_out)) { zoomSteps-- }
        }
        MapAttribution(Modifier.align(Alignment.BottomEnd))
        overlay()
    }
}

@Composable
private fun ZoomButton(sign: String, description: String, onClick: () -> Unit) {
    FilledTonalButton(onClick, Modifier.semantics { contentDescription = description }) {
        Text(sign, style = MaterialTheme.typography.titleLarge)
    }
}

/** The map fills its box. */
internal val FullMap: @Composable (MapSurfaceArgs) -> Unit = { MapLibreSurface(it, Modifier.fillMaxSize()) }
