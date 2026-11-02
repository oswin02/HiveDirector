package de.oswaldpitscheider.hivedirector.feature.hives.migrate

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** WA-12, WA-13, WA-15: moves hives with their colonies to an existing or a new apiary on a date. */
@Composable
internal fun MigrateScreen(
    source: MigrateSource,
    onClose: () -> Unit,
    viewModel: MigrateViewModel = hiltViewModel<MigrateViewModel, MigrateViewModel.Factory>(
        key = "migrate/$source",
        creationCallback = { it.create(source) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.hives_migrate_title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.fromName?.let { Text(stringResource(R.string.hives_migrate_from, it)) }
            if (state.hiveCount == 0) {
                EmptyMessage(stringResource(R.string.hives_migrate_none))
                return@Column
            }
            Text(pluralStringResource(R.plurals.hives_migrate_count, state.hiveCount, state.hiveCount), style = MaterialTheme.typography.titleMedium)
            val back = state.backTo?.let(MigrateTarget::Existing)
            val options = state.targets.map { (target, name) ->
                target to if (target == back) stringResource(R.string.hives_migrate_back, name) else name
            } + (MigrateTarget.New to stringResource(R.string.hives_migrate_new))
            PickerField<MigrateTarget?>(
                label = stringResource(R.string.hives_migrate_target),
                options = options,
                selected = state.target,
                onSelect = { it?.let(viewModel::selectTarget) },
            )
            if (state.target == MigrateTarget.New) {
                FormTextField(
                    label = stringResource(R.string.hives_migrate_new_name),
                    value = state.newName,
                    onValueChange = viewModel::setNewName,
                    error = state.errors[MigrateField.NAME]?.let { stringResource(it.message()) },
                )
            }
            DateField(
                label = stringResource(R.string.hives_move_date),
                date = state.date,
                latest = state.today,
                error = state.errors[MigrateField.DATE]?.let { stringResource(it.message()) },
                onPick = viewModel::setDate,
            )
            Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hives_migrate))
            }
        }
    }
    state.result?.let { result ->
        AlertDialog(
            onDismissRequest = onClose,
            text = { Text(pluralStringResource(R.plurals.hives_migrate_done, result.hives, result.hives, result.apiaryName)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(UiR.string.core_ui_ok)) } },
        )
    }
}
