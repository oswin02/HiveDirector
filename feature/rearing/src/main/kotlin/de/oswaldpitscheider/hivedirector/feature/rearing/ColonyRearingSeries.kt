package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * RS-32: the section of the colony detail, put there by `:app`: the rearing series of the queen cell the colony was formed
 * with, which a tap opens, and "Create queen" while it has none. Another colony shows nothing.
 */
@Composable
fun ColonyRearingSeries(
    colonyId: UUID,
    onOpen: (UUID) -> Unit,
    viewModel: ColonyRearingSeriesViewModel = hiltViewModel<ColonyRearingSeriesViewModel, ColonyRearingSeriesViewModel.Factory>(
        key = "rearing-colony/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val series = state.series ?: return
    Column {
        FactItem(
            stringResource(R.string.rearing_colony_cell),
            series.name ?: stringResource(R.string.rearing_link_deleted),
            modifier = Modifier.fillMaxWidth(),
            onClick = if (series.name != null) ({ onOpen(series.id) }) else null,
            icon = UiR.drawable.ic_hive,
        )
        if (state.offersQueen) {
            OutlinedButton(onClick = viewModel::createQueen, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rearing_queen_create)) }
        }
        state.error?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    }
}
