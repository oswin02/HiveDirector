package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** [onCreated] opens a new colony's detail; [onClose] returns otherwise. */
@Composable
internal fun ColonyEditScreen(
    id: UUID?,
    onCreated: (UUID) -> Unit,
    onClose: () -> Unit,
    viewModel: ColonyEditViewModel = hiltViewModel<ColonyEditViewModel, ColonyEditViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) {
        if (state.closed) state.createdId?.let(onCreated) ?: onClose()
    }

    val title = if (state.isNew) R.string.hives_colony_new else R.string.hives_colony_edit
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
            FormTextField(
                label = stringResource(R.string.hives_colony_name),
                value = form.name,
                onValueChange = { update(form.copy(name = it)) },
                error = state.errors[ColonyField.NAME]?.let { stringResource(it.message()) },
            )
            if (state.isNew) {
                // HM-21: place the new colony directly in a free hive.
                DropdownField(
                    label = stringResource(R.string.hives_colony_hive_optional),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.hives_colony_no_hive)) +
                        state.freeHives.map { it.id to it.name },
                    selected = form.hiveId,
                    onSelect = { update(form.copy(hiveId = it)) },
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
            FormTextField(
                label = stringResource(R.string.hives_colony_queen_year),
                value = form.queenYear,
                onValueChange = { update(form.copy(queenYear = it)) },
                error = state.errors[ColonyField.QUEEN_YEAR]?.let { stringResource(it.message()) },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = form.queenMarked == true,
                        role = Role.Checkbox,
                        onValueChange = { update(form.copy(queenMarked = it)) },
                    ),
            ) {
                Checkbox(checked = form.queenMarked == true, onCheckedChange = null)
                Text(stringResource(R.string.hives_colony_queen_marked), Modifier.padding(start = 8.dp))
            }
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
            )
            FormTextField(
                label = stringResource(R.string.hives_colony_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
        }
    }
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_MISSING -> R.string.hives_error_name_missing
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> R.string.hives_error_queen_year_range
    ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE -> R.string.hives_error_interval_range
    ValidationError.HIVE_OCCUPIED, ValidationError.HIVE_RETIRED, ValidationError.HIVE_NOT_FOUND -> R.string.hives_error_hive_taken
    else -> UiR.string.core_ui_error_number_format
}
