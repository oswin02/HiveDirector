package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.compose.foundation.clickable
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
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID

/** AL-05: "New apiary" and the existing ones for a position shared from a map app; the choice opens that apiary's edit. */
@Composable
internal fun SharedPositionScreen(onChoose: (UUID?) -> Unit, onClose: () -> Unit, viewModel: SharedPositionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.hives_shared_position_title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.hives_shared_position_new)) },
                    modifier = Modifier.clickable { onChoose(null) },
                )
                HorizontalDivider()
            }
            items(state.apiaries, key = { it.id }) { apiary ->
                ListItem(headlineContent = { Text(apiary.name) }, modifier = Modifier.clickable { onChoose(apiary.id) })
                HorizontalDivider()
            }
        }
    }
}
