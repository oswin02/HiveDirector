package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** CB-07: the honey supers and drone frames in a colony, the sums of its records. */
@HiltViewModel(assistedFactory = ColonyBoxesViewModel.Factory::class)
class ColonyBoxesViewModel @AssistedInject constructor(
    @Assisted colonyId: UUID,
    changes: CombChangeRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyBoxesViewModel
    }

    val state: StateFlow<CombChange.Boxes> = changes.observeOfColony(colonyId)
        .map(CombChange::boxesOf)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CombChange.Boxes(0, 0))
}

/** CB-07: "Honey supers: 2" and "Drone frames: 1" below the actions of the colony detail; a sum of 0 or below is not shown. */
@Composable
fun ColonyBoxes(
    colonyId: UUID,
    viewModel: ColonyBoxesViewModel = hiltViewModel<ColonyBoxesViewModel, ColonyBoxesViewModel.Factory>(
        key = "boxes/$colonyId",
        creationCallback = { it.create(colonyId) },
    ),
) {
    val boxes by viewModel.state.collectAsStateWithLifecycle()
    val lines = listOfNotNull(
        boxes.honeySupers.takeIf { it > 0 }?.let { stringResource(R.string.inspections_honey_supers_count, it) },
        boxes.droneFrames.takeIf { it > 0 }?.let { stringResource(R.string.inspections_drone_frames_count, it) },
    )
    if (lines.isEmpty()) return
    Column { lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) } }
}

/** CB-06: a record of combs and boxes in the colony history and "Recent"; a tap opens it (CB-05). */
@Composable
fun CombChangeHistoryRow(change: CombChange, onOpen: (UUID) -> Unit) {
    val summary = combSummary(change)
    ListItem(
        overlineContent = { Text(stringResource(R.string.inspections_combs_kind)) },
        headlineContent = { Text(rememberDateFormatter().format(change.date)) },
        supportingContent = summary.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
        modifier = Modifier.clickable { onOpen(change.meta.id) },
    )
}
