package de.oswaldpitscheider.hivedirector.feature.hives.colony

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
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.CheckboxRow
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.message
import java.util.UUID

/**
 * [onCreated] opens a new colony's detail; [onClose] returns otherwise. A new colony starts in [hiveId] when given
 * (HM-39); [onScanHive] opens the scanner to pick its hive (HM-40).
 */
@Composable
internal fun ColonyEditScreen(
    id: UUID?,
    onCreated: (UUID) -> Unit,
    onClose: () -> Unit,
    onScanHive: () -> Unit,
    hiveId: UUID? = null,
    viewModel: ColonyEditViewModel = hiltViewModel<ColonyEditViewModel, ColonyEditViewModel.Factory>(
        key = "$id/$hiveId",
        creationCallback = { it.create(id, hiveId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) {
        if (state.closed) state.createdId?.let(onCreated) ?: onClose()
    }

    val title = if (state.isNew) R.string.hives_colony_new else R.string.hives_colony_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormTextField(
                label = stringResource(R.string.hives_colony_name),
                value = form.name,
                onValueChange = { update(form.copy(name = it)) },
                error = state.errors[ColonyField.NAME]?.let { stringResource(it.message()) },
                hint = stringResource(R.string.hives_colony_name_hint),
            )
            if (state.isNew) {
                // HM-21: place the new colony directly in a free hive.
                HivePicker(
                    label = stringResource(R.string.hives_colony_hive_optional),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.hives_colony_no_hive)) +
                        state.freeHives.map { it.id to it.name },
                    selected = form.hiveId,
                    onSelect = { update(form.copy(hiveId = it)) },
                    onScan = onScanHive,
                    error = state.errors[ColonyField.HIVE]?.let { stringResource(it.message()) },
                )
            } else {
                DropdownField(
                    label = stringResource(R.string.hives_colony_status),
                    options = ColonyStatus.entries.map { it to stringResource(it.label()) },
                    selected = form.status,
                    onSelect = { update(form.copy(status = it)) },
                )
                if (state.leavesHive) {
                    Text(
                        stringResource(R.string.hives_colony_leaves_hive),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            // HM-26, HM-23: picked from a list, each year with its marking colour.
            DropdownField(
                label = stringResource(R.string.hives_colony_queen_year),
                options = listOf<Pair<Int?, String>>(null to stringResource(R.string.hives_colony_queen_year_unknown)) +
                    state.queenYears.map { option ->
                        option.year to option.colour?.let { "${option.year} · ${stringResource(it.label())}" }.orEmpty()
                    },
                selected = form.queenYear,
                onSelect = { update(form.copy(queenYear = it)) },
                error = state.errors[ColonyField.QUEEN_YEAR]?.let { stringResource(it.message()) },
                icon = { year -> QueenColour.forYear(year)?.let { colour -> { QueenDot(colour) } } },
            )
            CheckboxRow(stringResource(R.string.hives_colony_queen_marked), form.queenMarked == true, { update(form.copy(queenMarked = it)) })
            FormTextField(
                label = stringResource(R.string.hives_colony_queen_notes),
                value = form.queenNotes,
                onValueChange = { update(form.copy(queenNotes = it)) },
            )
            DropdownField(
                label = stringResource(R.string.hives_colony_origin),
                options = listOf<Pair<ColonyOrigin?, String>>(null to stringResource(R.string.hives_colony_origin_unknown)) +
                    ColonyOrigin.entries.map { it to stringResource(it.label()) },
                selected = form.origin,
                onSelect = { update(form.copy(origin = it)) },
            )
            FormTextField(
                label = stringResource(R.string.hives_colony_origin_notes),
                value = form.originNotes,
                onValueChange = { update(form.copy(originNotes = it)) },
            )
            FormTextField(
                label = stringResource(R.string.hives_colony_interval),
                value = form.inspectionIntervalDays,
                onValueChange = { update(form.copy(inspectionIntervalDays = it)) },
                error = state.errors[ColonyField.INTERVAL]?.let { stringResource(it.message()) },
                wholeNumber = true,
            )
            FormTextField(
                label = stringResource(R.string.hives_colony_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_colony_delete_title),
            text = stringResource(R.string.hives_colony_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}