package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import java.util.UUID

/** HM-39: puts an existing colony without a hive into the empty hive [hiveId] from a date. */
@Composable
internal fun PutInColonyScreen(
    hiveId: UUID,
    onClose: () -> Unit,
    viewModel: PutInColonyViewModel = hiltViewModel<PutInColonyViewModel, PutInColonyViewModel.Factory>(
        key = "put-in/$hiveId",
        creationCallback = { it.create(hiveId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.hives_put_in_colony), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(state.hiveName)
            if (state.colonies.isEmpty()) {
                EmptyMessage(stringResource(R.string.hives_put_in_none))
                return@Column
            }
            val unnamed = colonyLabel(null)
            val error = state.error?.let { stringResource(it.message()) }
            PickerField(
                label = stringResource(R.string.hives_put_in_colony_field),
                options = state.colonies.map { (id, name) -> Pair<UUID?, String>(id, name ?: unnamed) },
                selected = state.colonyId,
                onSelect = { it?.let(viewModel::selectColony) },
            )
            DateField(
                label = stringResource(R.string.hives_put_in_date),
                date = state.date,
                latest = state.today,
                error = error,
                onPick = viewModel::setDate,
            )
            FormActions(viewModel::save, saveEnabled = state.canSave)
        }
    }
}
