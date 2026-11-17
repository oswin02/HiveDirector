package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** SA-10: a correction of the honey stock; a new inventory enters what was counted. */
@Composable
internal fun HoneyCorrectionEditScreen(
    batchId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: HoneyCorrectionEditViewModel = hiltViewModel<HoneyCorrectionEditViewModel, HoneyCorrectionEditViewModel.Factory>(
        key = "correction/$batchId/$id",
        creationCallback = { it.create(batchId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = stringResource(if (state.isNew) R.string.correction_new else R.string.correction_edit) + (state.batchCode?.let { " · $it" } ?: "")
    ReadableScaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val inventory = state.isNew && form.reason == HoneyCorrectionReason.INVENTORY
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = stringResource(R.string.correction_date),
                date = form.date,
                latest = state.today,
                error = state.errors[CorrectionField.DATE]?.let { stringResource(R.string.sale_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            DropdownField(
                label = stringResource(R.string.correction_reason),
                options = HoneyCorrectionReason.entries.map { it to stringResource(it.labelRes()) },
                selected = form.reason,
                onSelect = { viewModel.update(form.copy(reason = it)) },
            )
            if (inventory) Text(stringResource(R.string.correction_inventory_hint))
            SwitchRow(stringResource(R.string.correction_loose), form.loose, { viewModel.update(form.copy(loose = it, amount = "")) })
            if (!form.loose) {
                if (state.jarSizes.size > 1) {
                    DropdownField(
                        label = stringResource(R.string.correction_jar_size),
                        options = state.jarSizes.map { it.toString() to it.toString() },
                        selected = form.jarGrams,
                        onSelect = { viewModel.update(form.copy(jarGrams = it)) },
                        error = state.errors[CorrectionField.JAR_SIZE]?.let { stringResource(R.string.correction_error_jar_size) },
                    )
                } else {
                    FormTextField(
                        label = stringResource(R.string.correction_jar_size),
                        value = form.jarGrams,
                        onValueChange = { viewModel.update(form.copy(jarGrams = it)) },
                        error = state.errors[CorrectionField.JAR_SIZE]?.let { stringResource(R.string.correction_error_jar_size) },
                        keyboardType = KeyboardType.Number,
                    )
                }
            }
            val amountLabel = when {
                inventory -> R.string.correction_counted
                form.loose -> R.string.correction_kilograms
                else -> R.string.correction_jars
            }
            FormTextField(
                label = stringResource(amountLabel),
                value = form.amount,
                onValueChange = { viewModel.update(form.copy(amount = it)) },
                error = state.errors[CorrectionField.AMOUNT]?.let { stringResource(it.amountMessage(inventory)) },
                keyboardType = KeyboardType.Decimal,
            )
            FormTextField(stringResource(R.string.correction_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.correction_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

private fun ValidationError.amountMessage(inventory: Boolean): Int = if (inventory) R.string.correction_error_inventory else R.string.correction_error_amount
