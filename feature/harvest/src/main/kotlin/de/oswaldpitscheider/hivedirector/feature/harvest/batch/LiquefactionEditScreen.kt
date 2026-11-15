package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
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
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** HQ-09: records a re-liquefying of a batch, or edits one; above 40 °C in the honey the form warns. */
@Composable
internal fun LiquefactionEditScreen(
    batchId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: LiquefactionEditViewModel = hiltViewModel<LiquefactionEditViewModel, LiquefactionEditViewModel.Factory>(
        key = "liquefaction/$batchId/$id",
        creationCallback = { it.create(batchId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_liquefaction_new else R.string.harvest_liquefaction_edit
    ReadableScaffold(topBar = { AppTopBar(listOfNotNull(stringResource(title), state.batchCode).joinToString(" · "), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateField(
                label = stringResource(R.string.harvest_liquefaction_date),
                date = form.date,
                latest = state.today,
                error = state.errors[LiquefactionField.DATE]?.let { stringResource(UiR.string.core_ui_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            FormTextField(
                label = stringResource(R.string.harvest_liquefaction_honey),
                value = form.honeyCelsius,
                onValueChange = { viewModel.update(form.copy(honeyCelsius = it)) },
                error = state.errors[LiquefactionField.HONEY]?.let { stringResource(R.string.harvest_liquefaction_error_temp) },
                wholeNumber = true,
            )
            if (state.aboveLimit) {
                Text(stringResource(R.string.harvest_liquefaction_warning), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            FormTextField(stringResource(R.string.harvest_liquefaction_device), form.device, { viewModel.update(form.copy(device = it)) })
            if (state.devices.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.devices.forEach { device ->
                        AssistChip(onClick = { viewModel.update(form.copy(device = device)) }, label = { Text(device) })
                    }
                }
            }
            FormTextField(
                label = stringResource(R.string.harvest_liquefaction_device_temp),
                value = form.deviceCelsius,
                onValueChange = { viewModel.update(form.copy(deviceCelsius = it)) },
                error = state.errors[LiquefactionField.DEVICE]?.let { stringResource(R.string.harvest_liquefaction_error_temp) },
                wholeNumber = true,
            )
            FormTextField(stringResource(R.string.harvest_liquefaction_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_liquefaction_delete_title),
            text = stringResource(R.string.harvest_liquefaction_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
