package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import de.oswaldpitscheider.hivedirector.feature.inspections.message
import java.util.UUID

@Composable
internal fun InspectionEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: InspectionEditViewModel = hiltViewModel<InspectionEditViewModel, InspectionEditViewModel.Factory>(
        key = "$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.inspections_new else R.string.inspections_edit
    Scaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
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
            Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
            DateField(
                label = stringResource(R.string.inspections_date),
                date = form.date,
                latest = state.today,
                error = state.errors[InspectionField.DATE]?.let { stringResource(it.message()) },
                onPick = { update(form.copy(date = it)) },
            )
            ScaleField(
                label = stringResource(R.string.inspections_strength),
                value = form.strength,
                error = state.errors[InspectionField.STRENGTH]?.let { stringResource(it.message()) },
                onPick = viewModel::pickStrength,
            )
            FormTextField(
                label = stringResource(R.string.inspections_brood_frames),
                value = form.broodFrames,
                onValueChange = { update(form.copy(broodFrames = it)) },
                error = state.errors[InspectionField.BROOD_FRAMES]?.let { stringResource(it.message()) },
                wholeNumber = true,
            )
            YesNoField(stringResource(R.string.inspections_eggs_seen), form.eggsSeen) { update(form.copy(eggsSeen = it)) }
            YesNoField(stringResource(R.string.inspections_open_brood_seen), form.openBroodSeen) { update(form.copy(openBroodSeen = it)) }
            YesNoField(stringResource(R.string.inspections_capped_brood_seen), form.cappedBroodSeen) {
                update(form.copy(cappedBroodSeen = it))
            }
            YesNoField(stringResource(R.string.inspections_queen_seen), form.queenSeen) { update(form.copy(queenSeen = it)) }
            DropdownField(
                label = stringResource(R.string.inspections_queen_cells),
                options = InspectionEditViewModel.QUEEN_CELL_OPTIONS.map { it to stringResource(it.label()) },
                selected = form.queenCells,
                onSelect = { update(form.copy(queenCells = it)) },
            )
            YesNoField(stringResource(R.string.inspections_queenless_suspected), form.queenlessSuspected) {
                update(form.copy(queenlessSuspected = it))
            }
            ScaleField(
                label = stringResource(R.string.inspections_food_stores),
                value = form.foodStores,
                error = state.errors[InspectionField.FOOD_STORES]?.let { stringResource(it.message()) },
                onPick = viewModel::pickFoodStores,
            )
            PersonField(
                label = stringResource(UiR.string.core_ui_person),
                none = stringResource(UiR.string.core_ui_person_none),
                options = state.persons,
                selected = form.personId,
                onSelect = { update(form.copy(personId = it)) },
            )
            FormTextField(
                label = stringResource(R.string.inspections_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
            if (!state.isNew) {
                OutlinedButton(onClick = viewModel::requestDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(UiR.string.core_ui_delete))
                }
            }
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.inspections_delete_title)) },
            text = { Text(stringResource(R.string.inspections_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}

/** IN-03: 1 to 5, or nothing picked for "not assessed". */
@Composable
private fun ScaleField(label: String, value: Int?, error: String?, onPick: (Int) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { number ->
                FilterChip(selected = value == number, onClick = { onPick(number) }, label = { Text("$number") })
            }
        }
        Text(
            error ?: stringResource(R.string.inspections_scale_hint),
            style = MaterialTheme.typography.bodySmall,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Yes, no, or nothing picked when it was not looked at. Tapping the picked answer clears it. */
@Composable
private fun YesNoField(label: String, value: Boolean?, onChange: (Boolean?) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilterChip(
            selected = value == true,
            onClick = { onChange(if (value == true) null else true) },
            label = { Text(stringResource(UiR.string.core_ui_yes)) },
        )
        FilterChip(
            selected = value == false,
            onClick = { onChange(if (value == false) null else false) },
            label = { Text(stringResource(UiR.string.core_ui_no)) },
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
