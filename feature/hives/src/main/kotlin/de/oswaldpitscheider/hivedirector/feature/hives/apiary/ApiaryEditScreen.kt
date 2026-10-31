package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.BackTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun ApiaryEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: ApiaryEditViewModel = hiltViewModel<ApiaryEditViewModel, ApiaryEditViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.hives_apiary_new else R.string.hives_apiary_edit
    Scaffold(topBar = { BackTopBar(stringResource(title), onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        val form = state.form
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormField(R.string.hives_apiary_name, form.name, state.errors[ApiaryField.NAME]) {
                viewModel.update(form.copy(name = it))
            }
            FormField(R.string.hives_apiary_location, form.locationText) { viewModel.update(form.copy(locationText = it)) }
            FormField(R.string.hives_apiary_latitude, form.latitude, state.errors[ApiaryField.LATITUDE]) {
                viewModel.update(form.copy(latitude = it))
            }
            FormField(R.string.hives_apiary_longitude, form.longitude, state.errors[ApiaryField.LONGITUDE]) {
                viewModel.update(form.copy(longitude = it))
            }
            FormField(R.string.hives_apiary_notes, form.notes, singleLine = false) { viewModel.update(form.copy(notes = it)) }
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
            title = { Text(stringResource(R.string.hives_apiary_delete_title)) },
            text = { Text(stringResource(R.string.hives_apiary_delete_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) }
            },
        )
    }
}

@Composable
private fun FormField(
    @StringRes label: Int,
    value: String,
    error: ValidationError? = null,
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it.message())) } },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Next else ImeAction.Default),
        modifier = Modifier.fillMaxWidth(),
    )
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_MISSING -> R.string.hives_error_name_missing
    ValidationError.COORDINATES_INCOMPLETE -> R.string.hives_error_coordinates_incomplete
    ValidationError.LATITUDE_OUT_OF_RANGE -> R.string.hives_error_latitude_range
    ValidationError.LONGITUDE_OUT_OF_RANGE -> R.string.hives_error_longitude_range
    else -> UiR.string.core_ui_error_number_format
}
