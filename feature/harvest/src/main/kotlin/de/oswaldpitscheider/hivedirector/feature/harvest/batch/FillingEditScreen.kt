package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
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

/** HQ-07, HQ-08: records a filling of a batch with its label numbers, or edits one; odd label numbers are asked about. */
@Composable
internal fun FillingEditScreen(
    batchId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    /** ST-06: the choice of the jar, lid and label item, from the stock feature; shows nothing while the business area is closed. */
    stockItems: @Composable (items: FillingStockItems, onChange: (FillingStockItems) -> Unit, isNew: Boolean) -> Unit = { _, _, _ -> },
    viewModel: FillingEditViewModel = hiltViewModel<FillingEditViewModel, FillingEditViewModel.Factory>(
        key = "filling/$batchId/$id",
        creationCallback = { it.create(batchId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_filling_new else R.string.harvest_filling_edit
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
                label = stringResource(R.string.harvest_filling_date),
                date = form.date,
                latest = state.today,
                error = state.errors[FillingField.DATE]?.let { stringResource(UiR.string.core_ui_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            FormTextField(
                label = stringResource(R.string.harvest_filling_jars),
                value = form.jars,
                onValueChange = { viewModel.update(form.copy(jars = it)) },
                error = state.errors[FillingField.JARS]?.let { stringResource(R.string.harvest_filling_error_jars) },
                wholeNumber = true,
            )
            val labelError = state.errors[FillingField.LABELS]?.let { stringResource(it.labelMessage()) }
            FormTextField(
                label = stringResource(R.string.harvest_filling_label_from),
                value = form.labelFrom,
                onValueChange = { viewModel.update(form.copy(labelFrom = it)) },
                error = labelError,
                hint = stringResource(R.string.harvest_filling_label_hint),
                wholeNumber = true,
            )
            FormTextField(
                label = stringResource(R.string.harvest_filling_label_to),
                value = form.labelTo,
                onValueChange = { viewModel.update(form.copy(labelTo = it)) },
                error = labelError,
                wholeNumber = true,
            )
            FormTextField(
                label = stringResource(R.string.harvest_filling_jar_size),
                value = form.jarGrams,
                onValueChange = { viewModel.update(form.copy(jarGrams = it)) },
                error = state.errors[FillingField.JAR_SIZE]?.let { stringResource(R.string.harvest_filling_error_size) },
                wholeNumber = true,
            )
            stockItems(form.items, { viewModel.update(form.copy(items = it)) }, state.isNew)
            FormTextField(stringResource(R.string.harvest_filling_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    state.confirm?.let { question ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirm,
            title = { Text(stringResource(R.string.harvest_filling_question_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.labelCount?.let { Text(stringResource(R.string.harvest_filling_question_count, it, question.jars)) }
                    if (question.overlapping.isNotEmpty()) {
                        Text(stringResource(R.string.harvest_filling_question_overlap, question.overlapping.joinToString(", ")))
                    }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::confirm) { Text(stringResource(R.string.harvest_filling_question_save)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissConfirm) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_filling_delete_title),
            text = stringResource(R.string.harvest_filling_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

private fun ValidationError.labelMessage(): Int = when (this) {
    ValidationError.LABEL_NUMBERS_INCOMPLETE -> R.string.harvest_filling_error_labels_incomplete
    ValidationError.LABEL_NUMBERS_ORDER -> R.string.harvest_filling_error_labels_order
    else -> R.string.harvest_filling_error_labels_invalid
}
