package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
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
import java.util.UUID

/** QN-01, QN-03 to QN-07, QN-10, HM-26: a queen on a screen of its own, with Save and, for a saved one, Delete (LF-13, LF-14). */
@Composable
internal fun QueenEditScreen(
    id: UUID?,
    colonyId: UUID?,
    onClose: () -> Unit,
    viewModel: QueenEditViewModel = hiltViewModel<QueenEditViewModel, QueenEditViewModel.Factory>(
        key = "queen-edit/$id/$colonyId",
        creationCallback = { it.create(id, colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.queens_new else R.string.queens_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        fun error(field: QueenField) = state.errors[field]
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // HM-26, HM-23: picked from a list, each year with its marking colour.
            DropdownField(
                label = stringResource(R.string.queens_year),
                options = listOf<Pair<Int?, String>>(null to stringResource(R.string.queens_year_unknown)) +
                    state.years.map { option -> option.year to listOfNotNull(option.year.toString(), option.colour?.let { stringResource(it.label()) }).joinToString(" · ") },
                selected = form.year,
                onSelect = { update(form.copy(year = it)) },
                error = error(QueenField.YEAR)?.let { stringResource(it.message()) },
                icon = { year -> QueenColour.forYear(year)?.let { colour -> { QueenDot(colour) } } },
            )
            FormTextField(
                label = stringResource(R.string.queens_number),
                value = form.number,
                onValueChange = { update(form.copy(number = it)) },
                error = error(QueenField.NUMBER)?.let { stringResource(it.message()) },
                maxLength = Queen.NUMBER_MAX_LENGTH,
            )
            if (state.assigning) {
                DateField(
                    label = stringResource(R.string.queens_from),
                    date = form.from,
                    error = error(QueenField.FROM)?.let { stringResource(it.message()) },
                    onPick = { update(form.copy(from = it)) },
                    latest = state.today,
                )
            }
            // QN-13: the queen who leaves the colony is replaced unless the beekeeper says otherwise.
            state.previousQueen?.let { previous ->
                DropdownField(
                    label = stringResource(R.string.queens_previous, queenName(previous)),
                    options = listOf<Pair<QueenStatus?, String>>(null to stringResource(R.string.queens_status_keep)) +
                        QueenStatus.entries.filter { it != QueenStatus.ACTIVE }.map { it to stringResource(it.label()) },
                    selected = state.previousStatus,
                    onSelect = viewModel::selectPreviousStatus,
                )
            }
            CheckboxRow(stringResource(R.string.queens_marked), form.marked, { update(form.copy(marked = it)) })
            CheckboxRow(stringResource(R.string.queens_clipped), form.clipped, { update(form.copy(clipped = it)) })
            DropdownField(
                label = stringResource(R.string.queens_breed),
                options = listOf<Pair<QueenBreed?, String>>(null to stringResource(R.string.queens_year_unknown)) + QueenBreed.entries.map { it to stringResource(it.label()) },
                selected = form.breed,
                onSelect = { update(form.copy(breed = it)) },
            )
            val textError = error(QueenField.TEXT)?.let { stringResource(it.message()) }
            FormTextField(stringResource(R.string.queens_line), form.line, { update(form.copy(line = it)) }, error = textError, maxLength = Queen.TEXT_MAX_LENGTH)
            DropdownField(
                label = stringResource(R.string.queens_origin),
                options = listOf<Pair<QueenOrigin?, String>>(null to stringResource(R.string.queens_year_unknown)) + QueenOrigin.entries.map { it to stringResource(it.label()) },
                selected = form.origin,
                onSelect = { update(form.copy(origin = it)) },
            )
            // QN-03: the status with the day it changed.
            DropdownField(
                label = stringResource(R.string.queens_status),
                options = QueenStatus.entries.map { it to stringResource(it.label()) },
                selected = form.status,
                onSelect = { update(form.copy(status = it)) },
            )
            DateField(
                label = stringResource(R.string.queens_status_date),
                date = form.statusDate,
                error = error(QueenField.STATUS_DATE)?.let { stringResource(it.message()) },
                onPick = { update(form.copy(statusDate = it)) },
                latest = state.today,
                onClear = { update(form.copy(statusDate = null)) },
            )
            // QN-05: an own queen or a text for one from outside.
            val none = stringResource(R.string.queens_none)
            val ownQueens = state.mothers.map { it.id to queenName(it) }
            PickerField(
                label = stringResource(R.string.queens_mother),
                options = listOf<Pair<UUID?, String>>(null to none) + ownQueens,
                selected = form.motherId,
                onSelect = { update(form.copy(motherId = it)) },
                error = error(QueenField.MOTHER)?.let { stringResource(it.message()) },
            )
            FormTextField(stringResource(R.string.queens_mother_text), form.motherText, { update(form.copy(motherText = it)) }, maxLength = Queen.TEXT_MAX_LENGTH)
            // QN-06: the kind of father, with an own queen as its source or a text.
            DropdownField(
                label = stringResource(R.string.queens_father),
                options = listOf<Pair<QueenFather?, String>>(null to none) + QueenFather.entries.map { it to stringResource(it.label()) },
                selected = form.father,
                onSelect = { update(form.copy(father = it)) },
                error = error(QueenField.FATHER)?.let { stringResource(it.message()) },
            )
            if (form.father == QueenFather.QUEEN || form.father == QueenFather.DRONE_COLONY) {
                PickerField(
                    label = stringResource(R.string.queens_father_queen),
                    options = listOf<Pair<UUID?, String>>(null to none) + ownQueens,
                    selected = form.fatherQueenId,
                    onSelect = { update(form.copy(fatherQueenId = it)) },
                )
            }
            if (form.father != null) {
                FormTextField(stringResource(R.string.queens_father_text), form.fatherText, { update(form.copy(fatherText = it)) }, maxLength = Queen.TEXT_MAX_LENGTH)
            }
            // QN-07: how she was mated, the station only at a mating station.
            DropdownField(
                label = stringResource(R.string.queens_mating),
                options = listOf<Pair<QueenMating?, String>>(null to none) + QueenMating.entries.map { it to stringResource(it.label()) },
                selected = form.mating,
                onSelect = { update(form.copy(mating = it)) },
            )
            if (form.mating == QueenMating.MATING_STATION) {
                FormTextField(stringResource(R.string.queens_mating_place), form.matingPlace, { update(form.copy(matingPlace = it)) }, maxLength = Queen.TEXT_MAX_LENGTH)
            }
            if (form.mating != null) {
                DateField(
                    label = stringResource(R.string.queens_mating_date),
                    date = form.matingDate,
                    error = null,
                    onPick = { update(form.copy(matingDate = it)) },
                    latest = state.today,
                    onClear = { update(form.copy(matingDate = null)) },
                )
            }
            FormTextField(stringResource(R.string.queens_notes), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.queens_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}
