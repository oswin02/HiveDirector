package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.TypeLabelFields
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** The container types (HV-28): add, edit and delete in a dialog, with prefix and label size. */
@Composable
internal fun ContainerTypesScreen(onBack: () -> Unit, viewModel: ContainerTypesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.harvest_container_types), onBack = onBack) {
                IconButton(onClick = viewModel::startAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.harvest_container_type_add))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item {
                Text(
                    stringResource(R.string.harvest_container_types_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (state.rows.isEmpty()) item { EmptyMessage(stringResource(R.string.harvest_container_types_empty)) }
            items(state.rows, key = { it.id }) { row ->
                ListItem(
                    headlineContent = { Text(row.name) },
                    supportingContent = {
                        val size = row.labelSize?.let { stringResource(R.string.harvest_container_type_size, it.widthMm, it.heightMm) }
                        val count = pluralStringResource(R.plurals.harvest_container_type_containers, row.containers, row.containers)
                        Text(listOfNotNull(row.prefix, size, count).joinToString(" · "))
                    },
                    modifier = Modifier.clickable { viewModel.startEdit(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
    state.form?.let { form -> ContainerTypeDialog(form, viewModel) }
}

@Composable
private fun ContainerTypeDialog(form: ContainerTypeForm, viewModel: ContainerTypesViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (form.id == null) R.string.harvest_container_type_new else R.string.harvest_container_type_edit)) },
        text = {
            Column {
                FormTextField(
                    label = stringResource(R.string.harvest_container_type_name),
                    value = form.name,
                    onValueChange = viewModel::edit,
                    error = form.error?.let { stringResource(it.message()) },
                    maxLength = ContainerType.NAME_MAX_LENGTH,
                )
                // HV-28: the prefix, offered from the name, and the label size.
                TypeLabelFields(
                    prefix = form.prefix,
                    onPrefix = viewModel::editPrefix,
                    width = form.labelWidth,
                    height = form.labelHeight,
                    onSize = viewModel::editLabelSize,
                    prefixError = form.prefixError,
                    sizeError = form.sizeError,
                    prefixPlaceholder = form.name.takeIf { it.isNotBlank() }?.let(HiveTypePrefixes::suggest),
                )
                form.inUseBy?.let { count ->
                    Text(
                        pluralStringResource(R.plurals.harvest_container_type_in_use, count, count),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = {
            Row {
                if (form.id != null) TextButton(onClick = viewModel::requestDelete) { Text(stringResource(UiR.string.core_ui_delete)) }
                TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) }
            }
        },
    )
    if (form.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_container_type_delete_title),
            text = stringResource(R.string.harvest_container_type_delete_text),
            onConfirm = viewModel::delete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

private fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_TOO_LONG -> R.string.harvest_container_error_long
    ValidationError.CONTAINER_TYPE_NAME_TAKEN -> R.string.harvest_container_type_error_taken
    else -> R.string.harvest_container_error_missing
}
