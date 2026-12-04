package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.OpeningDateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.WeeklyOpeningInput
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.TimeField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** RS-23, RS-24, RS-26: the form of a mating station; a saved one can be deleted. */
@Composable
internal fun MatingStationEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: MatingStationEditViewModel = hiltViewModel<MatingStationEditViewModel, MatingStationEditViewModel.Factory>(
        key = "station-edit/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.rearing_station_new else R.string.rearing_station_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Field(R.string.rearing_station_name, form.name, messages[StationField.NAME], MatingStation.NAME_MAX_LENGTH) { update(form.copy(name = it)) }
            Field(R.string.rearing_station_number, form.number, messages[StationField.NUMBER], MatingStation.NUMBER_MAX_LENGTH) {
                update(form.copy(number = it))
            }
            Field(R.string.rearing_station_drone_colony, form.droneColony, messages[StationField.DRONE_COLONY], MatingStation.DRONE_COLONY_MAX_LENGTH) {
                update(form.copy(droneColony = it))
            }
            Field(R.string.rearing_station_drone_line, form.droneLine, messages[StationField.DRONE_LINE], MatingStation.DRONE_LINE_MAX_LENGTH) {
                update(form.copy(droneLine = it))
            }
            Season(form, update, messages[StationField.SEASON])
            WeeklyTimes(state, viewModel, messages[StationField.OPENINGS])
            SingleDates(state, viewModel, messages[StationField.DATES])
            Field(R.string.rearing_station_meeting, form.meetingPoint, messages[StationField.MEETING_POINT], MatingStation.MEETING_POINT_MAX_LENGTH) {
                update(form.copy(meetingPoint = it))
            }
            FormTextField(
                label = stringResource(R.string.rearing_station_fee_input),
                value = form.fee,
                onValueChange = { update(form.copy(fee = it)) },
                error = messages[StationField.FEE],
                keyboardType = KeyboardType.Decimal,
            )
            Section(stringResource(R.string.rearing_station_warden))
            Text(stringResource(R.string.rearing_station_warden_note), style = MaterialTheme.typography.bodyMedium)
            Field(R.string.rearing_station_warden_name, form.wardenName) { update(form.copy(wardenName = it)) }
            FormTextField(
                label = stringResource(R.string.rearing_station_warden_phone),
                value = form.wardenPhone,
                onValueChange = { update(form.copy(wardenPhone = it)) },
                error = messages[StationField.PHONE],
                keyboardType = KeyboardType.Phone,
            )
            FormTextField(stringResource(R.string.rearing_station_rules), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.rearing_station_delete_title),
            text = stringResource(R.string.rearing_station_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
    state.changedTasks?.let { count ->
        NoticeDialog(
            text = pluralStringResource(R.plurals.rearing_changed, count, count),
            title = stringResource(R.string.rearing_changed_title),
            onDismiss = viewModel::acknowledgeChanges,
        )
    }
}

@Composable
private fun Field(label: Int, value: String, error: String? = null, maxLength: Int? = null, onChange: (String) -> Unit) {
    FormTextField(stringResource(label), value, onChange, error = error, maxLength = maxLength)
}

@Composable
private fun Season(form: MatingStationInput, update: (MatingStationInput) -> Unit, error: String?) {
    DateField(
        label = stringResource(R.string.rearing_station_season_start),
        date = form.seasonStart,
        error = null,
        onPick = { update(form.copy(seasonStart = it)) },
        onClear = { update(form.copy(seasonStart = null)) },
    )
    DateField(
        label = stringResource(R.string.rearing_station_season_end),
        date = form.seasonEnd,
        error = error,
        onPick = { update(form.copy(seasonEnd = it)) },
        onClear = { update(form.copy(seasonEnd = null)) },
    )
}

/** RS-23: up to 4 weekly opening times. */
@Composable
private fun WeeklyTimes(state: MatingStationEditState, viewModel: MatingStationEditViewModel, error: String?) {
    val form = state.form
    Section(stringResource(R.string.rearing_station_weekly))
    form.openings.forEachIndexed { index, opening ->
        fun change(changed: WeeklyOpeningInput) = viewModel.update(form.copy(openings = form.openings.replaced(index, changed)))
        DropdownField(
            label = stringResource(R.string.rearing_station_weekday),
            options = DayOfWeek.entries.map { it to weekdayName(it) },
            selected = opening.weekday,
            onSelect = { change(opening.copy(weekday = it)) },
        )
        Times(
            opening.from, opening.to, state.openingErrors[index]?.let { stringResource(it.message()) },
            removeLabel = stringResource(R.string.rearing_station_weekly_remove),
            onFrom = { change(opening.copy(from = it)) },
            onTo = { change(opening.copy(to = it)) },
            onRemove = { viewModel.removeOpening(index) },
        )
    }
    Add(R.string.rearing_station_weekly_add, form.openings.size < MatingStation.MAX_OPENINGS, error, viewModel::addOpening)
}

/** RS-23: up to 20 single opening dates. */
@Composable
private fun SingleDates(state: MatingStationEditState, viewModel: MatingStationEditViewModel, error: String?) {
    val form = state.form
    Section(stringResource(R.string.rearing_station_dates))
    form.openingDates.forEachIndexed { index, single ->
        fun change(changed: OpeningDateInput) = viewModel.update(form.copy(openingDates = form.openingDates.replaced(index, changed)))
        DateField(label = stringResource(R.string.rearing_station_date), date = single.date, error = null, onPick = { change(single.copy(date = it)) })
        Times(
            single.from, single.to, state.dateErrors[index]?.let { stringResource(it.message()) },
            removeLabel = stringResource(R.string.rearing_station_date_remove),
            onFrom = { change(single.copy(from = it)) },
            onTo = { change(single.copy(to = it)) },
            onRemove = { viewModel.removeOpeningDate(index) },
        )
    }
    Add(R.string.rearing_station_date_add, form.openingDates.size < MatingStation.MAX_OPENING_DATES, error, viewModel::addOpeningDate)
}

/** Begin and end of an opening time in one row, with the symbol that removes it. */
@Composable
private fun Times(
    from: LocalTime?,
    to: LocalTime?,
    error: String?,
    removeLabel: String,
    onFrom: (LocalTime) -> Unit,
    onTo: (LocalTime) -> Unit,
    onRemove: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { TimeField(stringResource(R.string.rearing_station_from), from, onFrom) }
        Column(Modifier.weight(1f)) { TimeField(stringResource(R.string.rearing_station_to), to, onTo) }
        IconButton(onClick = onRemove) { Icon(painterResource(UiR.drawable.ic_delete), contentDescription = removeLabel) }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun Add(label: Int, offered: Boolean, error: String?, onAdd: () -> Unit) {
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    if (offered) OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}

private fun <T> List<T>.replaced(index: Int, value: T): List<T> = mapIndexed { at, old -> if (at == index) value else old }
