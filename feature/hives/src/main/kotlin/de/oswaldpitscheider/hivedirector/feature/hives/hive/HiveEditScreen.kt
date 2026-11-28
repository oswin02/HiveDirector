package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.hiveTypeText
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import java.util.UUID

/** [onCreated] opens a new hive's detail (HM-14); [onClose] returns otherwise. */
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
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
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
                maxLength = HiveNumber.ENTERED_MAX_LENGTH,
            )
            FormTextField(
                label = stringResource(R.string.hives_hive_name),
                value = form.name,
                onValueChange = { viewModel.update(form.copy(name = it)) },
                maxLength = Hive.NAME_ENTERED_MAX_LENGTH,
            )
            // WA-13: an existing hive changes its apiary by migrating, from its detail.
            if (state.isNew) ApiaryPicker(state.apiaries, form.apiaryId) { viewModel.update(form.copy(apiaryId = it)) }
            TypePicker(state.typeChoices, form) { viewModel.update(it) }
            StatusPicker(form.status, state.errors[HiveField.STATUS]) { viewModel.update(form.copy(status = it)) }
            FormTextField(
                label = stringResource(R.string.hives_hive_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_hive_delete_title),
            text = stringResource(R.string.hives_hive_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDialog,
        )
    }
    if (state.deleteBlocked) {
        NoticeDialog(
            title = stringResource(R.string.hives_hive_delete_blocked_title),
            text = stringResource(R.string.hives_hive_delete_blocked_text),
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun ApiaryPicker(apiaries: List<ApiaryOption>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    ApiaryPickerField(
        label = stringResource(R.string.hives_hive_apiary),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.hives_hive_no_apiary)) +
            apiaries.map { it.id to it.name },
        selected = selected,
        onSelect = onSelect,
    )
}

/** HT-03: the types in their order, "No type" last; HT-06: "Deleted type" while the hive keeps one. */
@Composable
private fun TypePicker(choices: List<HiveTypeChoice>, form: HiveForm, onChange: (HiveForm) -> Unit) {
    val deleted = if (form.deletedType) listOf<Pair<HiveTypeChoice?, String>>(null to hiveTypeText(HiveTypeLabel.DeletedOwn)) else emptyList()
    PickerField(
        label = stringResource(UiR.string.core_ui_hive_type),
        options = deleted + choices.map<HiveTypeChoice, Pair<HiveTypeChoice?, String>> { it to hiveTypeText(it) },
        selected = if (form.deletedType) null else form.type,
        onSelect = { choice -> if (choice != null) onChange(form.copy(type = choice, deletedType = false)) },
    )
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
                stringResource(if (error == ValidationError.HIVE_OCCUPIED) R.string.hives_error_occupied else error.message()),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
            )
        }
    }
}
