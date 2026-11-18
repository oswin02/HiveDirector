package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import java.util.UUID

/** BT-09: records, changes or deletes a needle test; the percentage cleared shows while the numbers are typed. */
@Composable
internal fun NeedleTestEditScreen(
    id: UUID?,
    colonyId: UUID?,
    onClose: () -> Unit,
    viewModel: NeedleTestEditViewModel = hiltViewModel<NeedleTestEditViewModel, NeedleTestEditViewModel.Factory>(
        key = "needle-test/$id/$colonyId",
        creationCallback = { it.create(id, colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.queens_needle_new else R.string.queens_needle_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        @Composable fun error(field: NeedleTestField) = state.errors[field]?.let { stringResource(it.message()) }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = stringResource(R.string.queens_test_date),
                date = form.date,
                error = error(NeedleTestField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = state.today,
            )
            FormTextField(
                label = stringResource(R.string.queens_needle_tested),
                value = form.tested,
                onValueChange = { viewModel.update(form.copy(tested = it)) },
                error = error(NeedleTestField.TESTED),
                wholeNumber = true,
            )
            FormTextField(
                label = stringResource(R.string.queens_needle_cleared),
                value = form.cleared,
                onValueChange = { viewModel.update(form.copy(cleared = it)) },
                error = error(NeedleTestField.CLEARED),
                wholeNumber = true,
            )
            state.percent?.let { Text(stringResource(R.string.queens_needle_percent, it), style = MaterialTheme.typography.titleMedium) }
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.queens_delete_needle), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** BT-10: records, changes or deletes a powdered sugar test; bee weight, bees and infestation show while the numbers are typed. */
@Composable
internal fun SugarTestEditScreen(
    id: UUID?,
    colonyId: UUID?,
    onClose: () -> Unit,
    viewModel: SugarTestEditViewModel = hiltViewModel<SugarTestEditViewModel, SugarTestEditViewModel.Factory>(
        key = "sugar-test/$id/$colonyId",
        creationCallback = { it.create(id, colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.queens_sugar_new else R.string.queens_sugar_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        @Composable fun error(field: SugarTestField) = state.errors[field]?.let { stringResource(it.message()) }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = stringResource(R.string.queens_test_date),
                date = form.date,
                error = error(SugarTestField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = state.today,
            )
            FormTextField(
                label = stringResource(R.string.queens_sugar_gross),
                value = form.gross,
                onValueChange = { viewModel.update(form.copy(gross = it)) },
                error = error(SugarTestField.GROSS),
            )
            FormTextField(
                label = stringResource(R.string.queens_sugar_empty),
                value = form.empty,
                onValueChange = { viewModel.update(form.copy(empty = it)) },
                error = error(SugarTestField.EMPTY),
            )
            FormTextField(
                label = stringResource(R.string.queens_sugar_mites),
                value = form.mites,
                onValueChange = { viewModel.update(form.copy(mites = it)) },
                error = error(SugarTestField.MITES),
                wholeNumber = true,
            )
            state.result?.let { result ->
                Text(stringResource(R.string.queens_sugar_bees, result.beeWeightTenths / 10.0, result.bees), style = MaterialTheme.typography.bodyMedium)
                result.infestation?.let { Text(stringResource(R.string.queens_sugar_infestation, it), style = MaterialTheme.typography.titleMedium) }
            }
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.queens_delete_sugar), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}
