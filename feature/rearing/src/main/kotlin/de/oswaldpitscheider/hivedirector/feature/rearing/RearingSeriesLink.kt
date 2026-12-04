package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** RS-09: the name of a rearing series, which a tap opens; a deleted series is said so (SA-13). */
@Composable
fun RearingSeriesLink(
    seriesId: UUID,
    onOpen: (UUID) -> Unit,
    viewModel: RearingSeriesLinkViewModel = hiltViewModel<RearingSeriesLinkViewModel, RearingSeriesLinkViewModel.Factory>(
        key = "rearing-link/$seriesId",
        creationCallback = { it.create(seriesId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) return
    val name = state.name
    FactItem(
        stringResource(R.string.rearing_link),
        name ?: stringResource(R.string.rearing_link_deleted),
        modifier = Modifier.fillMaxWidth(),
        onClick = if (name != null) ({ onOpen(seriesId) }) else null,
        icon = UiR.drawable.ic_hive,
    )
}
