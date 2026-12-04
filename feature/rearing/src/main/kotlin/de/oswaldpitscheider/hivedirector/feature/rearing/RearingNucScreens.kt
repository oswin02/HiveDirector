package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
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
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.CheckboxRow
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalDate
import java.util.UUID

/** RS-14: adds mating nucs to a series: hives of the type mating nuc, free numbers, or both, with one day. */
@Composable
internal fun RearingNucsAddScreen(
    seriesId: UUID,
    onClose: () -> Unit,
    viewModel: RearingNucsAddViewModel = hiltViewModel<RearingNucsAddViewModel, RearingNucsAddViewModel.Factory>(
        key = "rearing-nucs/$seriesId",
        creationCallback = { it.create(seriesId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.rearing_nucs_add), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GivenField(form.givenDate, state.today, messages[NucField.DATE]) { viewModel.update(form.copy(givenDate = it)) }
            FormTextField(
                label = stringResource(R.string.rearing_nuc_numbers),
                value = form.numbers,
                onValueChange = { viewModel.update(form.copy(numbers = it)) },
                error = messages[NucField.NUMBER],
                singleLine = false,
            )
            Text(stringResource(R.string.rearing_nuc_numbers_hint), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.rearing_nuc_hives), style = MaterialTheme.typography.titleMedium)
            messages[NucField.HIVE]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            if (state.hives.isEmpty()) Text(stringResource(R.string.rearing_nuc_hives_none), style = MaterialTheme.typography.bodyMedium)
            Column {
                state.hives.forEach { hive ->
                    CheckboxRow(hive.name.orEmpty(), checked = hive.id in form.hiveIds, onCheckedChange = { viewModel.toggle(hive.id) })
                }
            }
            FormActions(viewModel::save)
        }
    }
}

/** RS-14: changes a mating nuc; it is removed here (LF-13). */
@Composable
internal fun RearingNucEditScreen(
    seriesId: UUID,
    cellId: UUID,
    onClose: () -> Unit,
    onOpenQueen: (UUID) -> Unit,
    viewModel: RearingNucEditViewModel = hiltViewModel<RearingNucEditViewModel, RearingNucEditViewModel.Factory>(
        key = "rearing-nuc/$cellId",
        creationCallback = { it.create(seriesId, cellId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.rearing_nuc), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        val deleted = stringResource(R.string.rearing_nuc_hive_deleted)
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PickerField(
                label = stringResource(R.string.rearing_nuc_hive),
                options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.rearing_nuc_hive_none)) + state.hives.map { it.id to (it.name ?: deleted) },
                selected = form.hiveId,
                onSelect = { viewModel.update(form.copy(hiveId = it)) },
                error = messages[NucField.HIVE],
            )
            FormTextField(
                label = stringResource(R.string.rearing_nuc_number),
                value = form.number,
                onValueChange = { viewModel.update(form.copy(number = it)) },
                error = messages[NucField.NUMBER],
                maxLength = RearingCell.LABEL_MAX_LENGTH,
            )
            GivenField(form.givenDate, state.today, messages[NucField.DATE]) { viewModel.update(form.copy(givenDate = it)) }
            DropdownField(
                label = stringResource(R.string.rearing_nuc_outcome),
                options = RearingOutcome.entries.map { it to stringResource(it.label()) },
                selected = form.outcome,
                onSelect = { viewModel.update(form.copy(outcome = it)) },
            )
            NucQueenPart(state, onCreate = viewModel::createQueen, onOpen = onOpenQueen)
            FormActions(viewModel::save, onDelete = viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.rearing_nuc_delete_title),
            text = stringResource(R.string.rearing_nuc_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** RS-18: the queen of the nuc, or "Create queen" for a laying one. */
@Composable
private fun NucQueenPart(state: RearingNucEditState, onCreate: () -> Unit, onOpen: (UUID) -> Unit) {
    state.queen?.let { queen ->
        FactItem(stringResource(R.string.rearing_nuc_queen), queenName(queen.year, queen.number), onClick = { onOpen(queen.id) })
    }
    if (!state.offersQueen) return
    OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rearing_queen_create)) }
    state.queenError?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
}

/** RS-14: the optional day the cell or queen was given; not in the future. */
@Composable
private fun GivenField(date: LocalDate?, today: LocalDate, error: String?, onPick: (LocalDate?) -> Unit) {
    DateField(label = stringResource(R.string.rearing_nuc_given), date = date, error = error, onPick = onPick, latest = today, onClear = { onPick(null) })
}
