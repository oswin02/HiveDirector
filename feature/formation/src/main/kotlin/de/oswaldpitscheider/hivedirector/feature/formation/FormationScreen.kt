package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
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
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalDate
import java.util.UUID

/** CF-13: a saved formation: kind, colonies and queen are shown, the date, the combs, the source and the notes can change. */
@Composable
internal fun FormationScreen(
    id: UUID,
    today: LocalDate = LocalDate.now(),
    onClose: () -> Unit,
    onOpenColony: (UUID) -> Unit,
    viewModel: FormationViewModel = hiltViewModel<FormationViewModel, FormationViewModel.Factory>(
        key = "formation-page/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val formation = state.formation
    val form = state.form
    @Composable fun error(field: FormationPageField) = state.errors[field]?.let { stringResource(it.message()) }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.formation_page_title), onBack = onClose) }) { padding ->
        if (state.loading || formation == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val deleted = stringResource(R.string.formation_formed_deleted_colony)
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Fact(stringResource(R.string.formation_page_kind), stringResource(formation.kind.label()))
            formation.motherColonyId?.let { mother ->
                Fact(stringResource(R.string.formation_page_mother), state.motherName ?: deleted, onClick = state.motherName?.let { { onOpenColony(mother) } })
            }
            Fact(stringResource(R.string.formation_page_colony), state.colonyName ?: stringResource(R.string.formation_page_unnamed), onClick = { onOpenColony(formation.colonyId) })
            Fact(
                stringResource(R.string.formation_page_queen),
                when (formation.queenGiven) {
                    QueenGiven.CELL -> stringResource(R.string.formation_page_queen_cell)
                    QueenGiven.NONE -> stringResource(R.string.formation_page_queen_none)
                    QueenGiven.QUEEN -> stringResource(R.string.formation_page_queen_queen, state.queen?.let { queenText(it.year, it.number) }.orEmpty())
                },
            )
            DateField(
                label = stringResource(R.string.formation_date),
                date = form.date,
                error = error(FormationPageField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = today,
            )
            if (formation.kind.isSplit) {
                FormTextField(stringResource(R.string.formation_brood_frames), form.broodFrames, { viewModel.update(form.copy(broodFrames = it)) }, error = error(FormationPageField.FRAMES), wholeNumber = true, hint = stringResource(R.string.formation_page_frames_hint))
                FormTextField(stringResource(R.string.formation_food_frames), form.foodFrames, { viewModel.update(form.copy(foodFrames = it)) }, error = error(FormationPageField.FRAMES), wholeNumber = true)
            }
            if (formation.kind == de.oswaldpitscheider.hivedirector.core.model.FormationKind.PURCHASED || formation.kind == de.oswaldpitscheider.hivedirector.core.model.FormationKind.PACKAGE) {
                FormTextField(stringResource(R.string.formation_source), form.source, { viewModel.update(form.copy(source = it)) }, error = error(FormationPageField.SOURCE), maxLength = 60)
            }
            FormTextField(stringResource(R.string.formation_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(onSave = viewModel::save, onDelete = viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.formation_page_delete_title),
            text = stringResource(R.string.formation_page_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** A label above a value; a tap opens what it names when [onClick] is given. */
@Composable
private fun Fact(label: String, value: String, onClick: (() -> Unit)? = null) {
    ListItem(
        overlineContent = { Text(label, style = MaterialTheme.typography.labelMedium) },
        headlineContent = { Text(value) },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}
