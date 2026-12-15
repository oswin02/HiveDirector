package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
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
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Records a trip, or edits one (VL-02 to VL-05, VL-07). */
@Composable
internal fun TripEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: TripEditViewModel = hiltViewModel<TripEditViewModel, TripEditViewModel.Factory>(
        key = "trip/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.logbook_trip_new else R.string.logbook_trip_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isNew) {
                DropdownField(
                    label = stringResource(UiR.string.core_ui_person),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.logbook_person_choose)) + state.personOptions,
                    selected = form.personId,
                    onSelect = { viewModel.update(form.copy(personId = it)) },
                    error = if (state.personMissing) stringResource(R.string.logbook_person_missing) else null,
                )
            }
            DateField(
                label = stringResource(R.string.logbook_trip_date),
                date = form.date,
                latest = state.today,
                error = state.errors[TripField.DATE]?.let { stringResource(R.string.logbook_trip_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            DropdownField(
                label = stringResource(R.string.logbook_trip_vehicle),
                options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.logbook_trip_vehicle_choose)) + state.vehicles,
                selected = form.vehicleId,
                onSelect = viewModel::chooseVehicle,
                error = state.errors[TripField.VEHICLE]?.let { stringResource(R.string.logbook_trip_error_vehicle) },
            )
            FormTextField(
                label = stringResource(R.string.logbook_trip_distance),
                value = form.distance,
                onValueChange = { viewModel.update(form.copy(distance = it.filter(Char::isDigit).take(6))) },
                wholeNumber = true,
                error = state.errors[TripField.DISTANCE]?.let { stringResource(R.string.logbook_trip_error_distance) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FormTextField(
                    label = stringResource(R.string.logbook_trip_start_reading),
                    value = form.startKm,
                    onValueChange = { viewModel.update(form.copy(startKm = it.filter(Char::isDigit).take(7))) },
                    modifier = Modifier.weight(1f),
                    wholeNumber = true,
                )
                FormTextField(
                    label = stringResource(R.string.logbook_trip_end_reading),
                    value = form.endKm,
                    onValueChange = { viewModel.update(form.copy(endKm = it.filter(Char::isDigit).take(7))) },
                    modifier = Modifier.weight(1f),
                    wholeNumber = true,
                )
            }
            val readingsError = state.errors[TripField.READINGS]
            if (readingsError != null) {
                val message = if (readingsError == ValidationError.END_BEFORE_START) R.string.logbook_trip_error_end_before_start else R.string.logbook_trip_error_readings_incomplete
                Text(stringResource(message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.logbook_trip_readings_hint), style = MaterialTheme.typography.bodySmall)
            }
            Place(
                label = stringResource(R.string.logbook_trip_from),
                apiaries = state.apiaries,
                choice = form.fromChoice,
                text = form.fromText,
                onChoice = { viewModel.update(form.chooseFrom(it)) },
                onText = { viewModel.update(form.copy(fromText = it)) },
            )
            Place(
                label = stringResource(R.string.logbook_trip_to),
                apiaries = state.apiaries,
                choice = form.toChoice,
                text = form.toText,
                onChoice = { viewModel.update(form.chooseTo(it)) },
                onText = { viewModel.update(form.copy(toText = it)) },
            )
            FormTextField(stringResource(R.string.logbook_trip_purpose), form.purpose, { viewModel.update(form.copy(purpose = it)) })
            // VL-05: the last purposes for a quick choice.
            if (state.purposes.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    state.purposes.forEach { purpose -> AssistChip(onClick = { viewModel.update(form.copy(purpose = purpose)) }, label = { Text(purpose) }) }
                }
            }
            if (state.readOnly) {
                Text(stringResource(R.string.logbook_trip_read_only), style = MaterialTheme.typography.bodyMedium)
            } else {
                FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
            }
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.logbook_trip_delete_title),
            text = stringResource(R.string.logbook_trip_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

/** Start or destination: an apiary or home (VL-10), or free text while neither is chosen (VL-02). */
@Composable
private fun Place(label: String, apiaries: List<Pair<UUID, String>>, choice: UUID?, text: String, onChoice: (UUID?) -> Unit, onText: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ApiaryPickerField(
            label = label + " · " + stringResource(R.string.logbook_trip_place_choice),
            options = listOf<Pair<UUID?, String>>(
                null to stringResource(R.string.logbook_trip_place_none),
                HOME_PLACE to stringResource(R.string.logbook_place_home),
            ) + apiaries,
            selected = choice,
            onSelect = onChoice,
            notApiaries = setOf(HOME_PLACE),
        )
        if (choice == null) FormTextField(stringResource(R.string.logbook_trip_place_text), text, onText)
    }
}
