package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold

/** The vehicles: added, renamed and marked inactive (VL-01). */
@Composable
internal fun VehiclesScreen(onBack: () -> Unit, viewModel: VehiclesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.vehicles_title), onBack = onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Button(onClick = viewModel::startAdding, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.vehicles_add)) } }
            if (state.vehicles.isEmpty()) item { Text(stringResource(R.string.vehicles_empty)) }
            items(state.vehicles, key = { it.meta.id }) { vehicle -> VehicleItem(vehicle, viewModel) }
        }
    }
    state.editing?.let { VehicleDialog(it, state.error, viewModel) }
}

@Composable
private fun VehicleItem(vehicle: Vehicle, viewModel: VehiclesViewModel) {
    Column {
        ListItem(
            headlineContent = { Text(vehicle.name) },
            supportingContent = {
                val parts = listOfNotNull(vehicle.plate, stringResource(R.string.vehicles_inactive).takeIf { !vehicle.active })
                if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
            },
            trailingContent = {
                Column {
                    TextButton(onClick = { viewModel.startEditing(vehicle.meta.id) }) { Text(stringResource(UiR.string.core_ui_edit)) }
                    TextButton(onClick = { viewModel.setActive(vehicle.meta.id, !vehicle.active) }) {
                        Text(stringResource(if (vehicle.active) R.string.vehicles_make_inactive else R.string.vehicles_make_active))
                    }
                }
            },
        )
        HorizontalDivider()
    }
}

@Composable
private fun VehicleDialog(edit: VehicleEdit, error: ValidationError?, viewModel: VehiclesViewModel) {
    var name by remember(edit) { mutableStateOf(edit.name) }
    var plate by remember(edit) { mutableStateOf(edit.plate) }
    AlertDialog(
        onDismissRequest = viewModel::cancelEditing,
        title = { Text(stringResource(if (edit.id == null) R.string.vehicles_add else UiR.string.core_ui_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormTextField(
                    label = stringResource(R.string.vehicles_name),
                    value = name,
                    onValueChange = { name = it },
                    error = error?.let { stringResource(if (it == ValidationError.NAME_TOO_LONG) R.string.vehicles_error_name_too_long else R.string.vehicles_error_name_missing) },
                )
                FormTextField(stringResource(R.string.vehicles_plate), plate, { plate = it })
            }
        },
        confirmButton = { TextButton(onClick = { viewModel.save(edit.id, name, plate) }) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = { TextButton(onClick = viewModel::cancelEditing) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
