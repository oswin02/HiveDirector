package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Checkbox
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * The containers (HV-26): add, rename and delete in a dialog; a long press selects containers for labels (QR-43), and the
 * top bar prints them, or prints labels in advance while nothing is selected (QR-44).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ContainersScreen(onPrintLabels: (List<UUID>?) -> Unit, onBack: () -> Unit, viewModel: ContainersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selecting = state.selected.isNotEmpty()
    BackHandler(enabled = selecting, onBack = viewModel::clearSelection)
    ReadableScaffold(
        topBar = {
            if (selecting) {
                AppTopBar(stringResource(R.string.harvest_container_labels), onBack = viewModel::clearSelection) {
                    IconButton(onClick = { onPrintLabels(state.selected) }) {
                        Icon(painterResource(UiR.drawable.ic_print), stringResource(R.string.harvest_container_labels))
                    }
                }
            } else {
                AppTopBar(stringResource(R.string.harvest_containers), onBack = onBack) {
                    IconButton(onClick = { onPrintLabels(null) }) {
                        Icon(painterResource(UiR.drawable.ic_print), stringResource(R.string.harvest_container_labels_in_advance))
                    }
                    IconButton(onClick = viewModel::startAdd) {
                        Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.harvest_container_add))
                    }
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
                    stringResource(R.string.harvest_containers_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (state.rows.isEmpty()) item { EmptyMessage(stringResource(R.string.harvest_containers_empty)) }
            items(state.rows, key = { it.id }) { row ->
                ListItem(
                    leadingContent = if (selecting) {
                        { Checkbox(checked = row.id in state.selected, onCheckedChange = { viewModel.toggleSelection(row.id) }) }
                    } else {
                        null
                    },
                    headlineContent = { Text(row.name) },
                    supportingContent = { Text(row.batchCode?.let { stringResource(R.string.harvest_container_in_use, it) } ?: stringResource(R.string.harvest_container_free)) },
                    modifier = Modifier.combinedClickable(
                        onLongClickLabel = stringResource(R.string.harvest_container_select),
                        onLongClick = { viewModel.toggleSelection(row.id) },
                        onClick = { if (selecting) viewModel.toggleSelection(row.id) else viewModel.startEdit(row.id) },
                    ),
                )
                HorizontalDivider()
            }
        }
    }
    state.form?.let { form -> ContainerDialog(form, viewModel) }
}

@Composable
private fun ContainerDialog(form: ContainerForm, viewModel: ContainersViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (form.id == null) R.string.harvest_container_new else R.string.harvest_container_edit)) },
        text = {
            FormTextField(
                label = stringResource(R.string.harvest_container_name),
                value = form.name,
                onValueChange = viewModel::edit,
                error = form.error?.let { stringResource(it.message()) },
                maxLength = 20,
            )
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = {
            androidx.compose.foundation.layout.Row {
                if (form.id != null) TextButton(onClick = viewModel::requestDelete) { Text(stringResource(UiR.string.core_ui_delete)) }
                TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) }
            }
        },
    )
    if (form.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_container_delete_title),
            text = stringResource(R.string.harvest_container_delete_text),
            onConfirm = viewModel::delete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

private fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_TOO_LONG -> R.string.harvest_container_error_long
    ValidationError.CONTAINER_NAME_TAKEN -> R.string.harvest_container_error_taken
    else -> R.string.harvest_container_error_missing
}
