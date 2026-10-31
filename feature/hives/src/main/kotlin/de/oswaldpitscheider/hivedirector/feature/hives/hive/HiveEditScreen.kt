package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** [onCreated] opens a new hive's detail with its QR code (HM-14); [onClose] returns otherwise. */
@Composable
internal fun HiveEditScreen(
    id: UUID?,
    onCreated: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: HiveEditViewModel = hiltViewModel<HiveEditViewModel, HiveEditViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) {
        if (state.closed) state.createdId?.let(onCreated) ?: onClose()
    }

    val title = if (state.isNew) R.string.hives_hive_new else R.string.hives_hive_edit
    Scaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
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
            FormTextField(
                label = stringResource(R.string.hives_hive_number),
                value = form.number,
                onValueChange = { viewModel.update(form.copy(number = it)) },
                error = state.errors[HiveField.NUMBER]?.let { stringResource(it.message()) },
            )
            FormTextField(
                label = stringResource(R.string.hives_hive_name),
                value = form.name,
                onValueChange = { viewModel.update(form.copy(name = it)) },
            )
            ApiaryPicker(state.apiaries, form.apiaryId) { viewModel.update(form.copy(apiaryId = it)) }
            StatusPicker(form.status, state.errors[HiveField.STATUS]) { viewModel.update(form.copy(status = it)) }
            FormTextField(
                label = stringResource(R.string.hives_hive_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApiaryPicker(apiaries: List<ApiaryOption>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val none = stringResource(R.string.hives_hive_no_apiary)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = apiaries.find { it.id == selected }?.name ?: none,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.hives_hive_apiary)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(none) }, onClick = { onSelect(null); expanded = false })
            apiaries.forEach { apiary ->
                DropdownMenuItem(text = { Text(apiary.name) }, onClick = { onSelect(apiary.id); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusPicker(selected: HiveStatus, error: ValidationError?, onSelect: (HiveStatus) -> Unit) {
    val options = listOf(HiveStatus.ACTIVE to R.string.hives_status_active, HiveStatus.RETIRED to R.string.hives_status_retired)
    Column {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (status, label) ->
                SegmentedButton(
                    selected = status == selected,
                    onClick = { onSelect(status) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) { Text(stringResource(label)) }
            }
        }
        if (error != null) {
            Text(
                stringResource(error.message()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
            )
        }
    }
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.HIVE_NUMBER_TOO_LONG -> R.string.hives_error_number_too_long
    ValidationError.HIVE_NUMBER_CONTAINS_PIPE -> R.string.hives_error_number_pipe
    ValidationError.HIVE_NUMBER_TAKEN -> R.string.hives_error_number_taken
    ValidationError.HIVE_OCCUPIED -> R.string.hives_error_occupied
    else -> R.string.hives_error_number_missing
}
