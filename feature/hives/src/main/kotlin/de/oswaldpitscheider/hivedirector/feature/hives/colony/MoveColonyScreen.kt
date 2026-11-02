package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import java.util.UUID

@Composable
internal fun MoveColonyScreen(
    id: UUID,
    onClose: () -> Unit,
    viewModel: MoveColonyViewModel = hiltViewModel<MoveColonyViewModel, MoveColonyViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.currentHiveName == null && !state.loading) R.string.hives_place else R.string.hives_move_title
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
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
            Text(colonyLabel(state.colonyName))
            state.currentHiveName?.let { Text(stringResource(R.string.hives_move_current, it)) }
            if (state.freeHives.isEmpty()) {
                EmptyMessage(stringResource(R.string.hives_move_no_free))
                return@Column
            }
            PickerField(
                label = stringResource(if (state.currentHiveName == null) R.string.hives_colony_hive else R.string.hives_move_target),
                options = state.freeHives.map { it.id to it.name },
                selected = state.hiveId,
                onSelect = { it?.let(viewModel::selectHive) },
                error = state.errors[MoveField.HIVE]?.let { stringResource(it.message()) },
            )
            DateField(
                label = stringResource(R.string.hives_move_date),
                date = state.date,
                latest = state.today,
                error = state.errors[MoveField.DATE]?.let { stringResource(it.message()) },
                onPick = viewModel::setDate,
            )
            Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
        }
    }
}
