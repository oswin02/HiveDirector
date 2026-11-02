package de.oswaldpitscheider.hivedirector.feature.harvest.batch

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.feature.harvest.message
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun BatchEditScreen(
    id: UUID?,
    onCreated: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: BatchEditViewModel = hiltViewModel<BatchEditViewModel, BatchEditViewModel.Factory>(
        key = "batch/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.created) { state.created?.let(onCreated) }
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_batch_new else R.string.harvest_batch_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                FormTextField(
                    label = stringResource(R.string.harvest_batch_code),
                    value = form.code,
                    onValueChange = { update(form.copy(code = it)) },
                    error = messages[BatchField.CODE],
                )
                Text(
                    stringResource(R.string.harvest_batch_code_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // HV-11: the extraction is not in the future.
            DateField(
                label = stringResource(R.string.harvest_batch_date),
                date = form.date,
                latest = state.today,
                error = messages[BatchField.DATE],
                onPick = { update(form.copy(date = it)) },
            )
            FormTextField(stringResource(R.string.harvest_batch_extractor), form.extractorName, { update(form.copy(extractorName = it)) })
            FormTextField(stringResource(R.string.harvest_batch_honey_type), form.honeyType, { update(form.copy(honeyType = it)) })
            FormTextField(stringResource(R.string.harvest_batch_notes), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
            if (!state.isNew) {
                OutlinedButton(onClick = viewModel::requestDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(UiR.string.core_ui_delete))
                }
            }
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.harvest_batch_delete_title)) },
            text = { Text(stringResource(R.string.harvest_batch_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}
