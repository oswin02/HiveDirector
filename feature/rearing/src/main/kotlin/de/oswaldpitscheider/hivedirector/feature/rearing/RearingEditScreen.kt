package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.ui.component.nameRes
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.SignedCountRow
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.component.queenName
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** RS-01, RS-05, RS-07, RS-08: the form of a rearing series; a saved one can be deleted. */
@Composable
internal fun RearingEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: RearingEditViewModel = hiltViewModel<RearingEditViewModel, RearingEditViewModel.Factory>(
        key = "rearing-edit/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.rearing_new else R.string.rearing_edit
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
            FormTextField(
                label = stringResource(R.string.rearing_name),
                value = form.name,
                onValueChange = { update(form.copy(name = it)) },
                error = messages[RearingField.NAME],
                maxLength = RearingSeries.NAME_MAX_LENGTH,
            )
            // RS-01: the day of grafting may be in the future.
            DateField(label = stringResource(R.string.rearing_graft_date), date = form.graftDate, error = null, onPick = { update(form.copy(graftDate = it)) })
            BreederFields(state, update, messages[RearingField.BREEDER])
            ExclusionHint(state.exclusion)
            ColonyField(stringResource(R.string.rearing_starter), state.colonies, form.starterId, messages[RearingField.STARTER]) {
                update(form.copy(starterId = it))
            }
            ColonyField(stringResource(R.string.rearing_finisher), state.colonies, form.finisherId, messages[RearingField.FINISHER]) {
                update(form.copy(finisherId = it))
            }
            SeriesHints(state.hints, onForm = true)
            StationFields(state, update, messages[RearingField.STATION])
            FormTextField(
                label = stringResource(R.string.rearing_grafted),
                value = form.grafted,
                onValueChange = { update(form.copy(grafted = it)) },
                error = messages[RearingField.GRAFTED],
                wholeNumber = true,
            )
            if (!state.isNew) LaterCounts(form, state.layingNucs, update, messages)
            FormTextField(stringResource(R.string.rearing_notes), form.notes, { update(form.copy(notes = it)) }, singleLine = false)
            if (state.isNew) Steps(state.steps, form.stationId != null, viewModel, messages[RearingField.STEPS])
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.rearing_delete_title),
            text = stringResource(R.string.rearing_delete_text),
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

/** RS-12: what became of the larvae of a saved series. */
@Composable
private fun LaterCounts(form: RearingForm, layingNucs: Int?, update: (RearingForm) -> Unit, messages: Map<RearingField, String>) {
    @Composable
    fun field(label: Int, value: String, field: RearingField, change: (String) -> RearingForm) =
        FormTextField(stringResource(label), value, { update(change(it)) }, error = messages[field], wholeNumber = true)
    field(R.string.rearing_accepted, form.accepted, RearingField.ACCEPTED) { form.copy(accepted = it) }
    field(R.string.rearing_capped, form.capped, RearingField.CAPPED) { form.copy(capped = it) }
    field(R.string.rearing_hatched, form.hatched, RearingField.HATCHED) { form.copy(hatched = it) }
    // RS-16: with mating nucs their outcomes count.
    if (layingNucs == null) {
        field(R.string.rearing_laying, form.laying, RearingField.LAYING) { form.copy(laying = it) }
    } else {
        Text(stringResource(R.string.rearing_laying_nucs, layingNucs), style = MaterialTheme.typography.bodyMedium)
    }
}

/** RS-11: the colony of the breeder queen is excluded from breeding, with the reason (BT-12). */
@Composable
private fun ExclusionHint(exclusion: BreedingExclusion?) {
    if (exclusion == null) return
    WarningText(stringResource(R.string.rearing_hint_excluded, stringResource(exclusion.nameRes())))
}

/** RS-01: an own queen or a text for one from outside. */
@Composable
private fun BreederFields(state: RearingEditState, update: (RearingForm) -> Unit, error: String?) {
    val form = state.form
    val deleted = stringResource(R.string.rearing_queen_deleted)
    PickerField(
        label = stringResource(R.string.rearing_breeder),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.rearing_breeder_none)) +
            state.queens.map { it.id to if (it.deleted) deleted else queenName(it.year, it.number) },
        selected = form.breederQueenId,
        onSelect = { update(form.copy(breederQueenId = it)) },
        error = error,
    )
    FormTextField(
        label = stringResource(R.string.rearing_breeder_text),
        value = form.breederText,
        onValueChange = { update(form.copy(breederText = it)) },
        maxLength = RearingSeries.BREEDER_TEXT_MAX_LENGTH,
    )
}

/** RS-01, LO-12: picks an active colony, or none. */
@Composable
private fun ColonyField(label: String, colonies: List<SeriesColony>, selected: UUID?, error: String?, onSelect: (UUID?) -> Unit) {
    PickerField(
        label = label,
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.rearing_colony_none)) + colonies.map { it.id to seriesColonyText(it) },
        selected = selected,
        onSelect = onSelect,
        error = error,
    )
}

/** RS-27, RS-29: names a mating station, shows its drone colony, opening times and rules, and the hint about its days. */
@Composable
private fun StationFields(state: RearingEditState, update: (RearingForm) -> Unit, error: String?) {
    val form = state.form
    val options = state.stations.map { it.id to if (it.deleted) stringResource(R.string.rearing_station_deleted, it.name) else it.name }
    PickerField(
        label = stringResource(R.string.rearing_station),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.rearing_station_none)) + options,
        selected = form.stationId,
        onSelect = { update(form.copy(stationId = it)) },
        error = error,
    )
    state.station?.let { station ->
        station.droneColony?.let { Text(stringResource(R.string.rearing_row_value, stringResource(R.string.rearing_station_drone_colony), it)) }
        Text(stringResource(R.string.rearing_station_openings), style = MaterialTheme.typography.titleSmall)
        OpeningTimes(station)
        station.notes?.let { Text(stringResource(R.string.rearing_row_value, stringResource(R.string.rearing_station_rules), it)) }
    }
    StationNoticeText(state.stationNotice, onForm = true)
}

/** RS-05: each step with its calculated date, switched off and moved by days. */
@Composable
private fun Steps(steps: List<StepRow>, atStation: Boolean, viewModel: RearingEditViewModel, error: String?) {
    val dates = rememberDateFormatter()
    HorizontalDivider()
    Text(stringResource(R.string.rearing_steps), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.rearing_steps_hint), style = MaterialTheme.typography.bodyMedium)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    steps.forEach { row ->
        val title = stringResource(row.step.title())
        Column {
            SwitchRow(
                label = row.date?.let { stringResource(R.string.rearing_step_label, title, dates.format(it)) }
                    ?: stringResource(R.string.rearing_step_no_day, title),
                checked = row.on,
                onCheckedChange = { viewModel.setStep(row.step, row.day, it) },
            )
            // RS-28: with a mating station the eggs are due on the day of fetching, whatever their day.
            if (row.on && !(atStation && row.step == RearingStep.LAYING)) {
                val label = if (row.step == RearingStep.FROM_STATION) R.string.rearing_step_days_after_bringing else R.string.rearing_step_day
                SignedCountRow(
                    label = stringResource(label, title),
                    value = row.day,
                    range = RearingSeries.DAYS,
                    onChange = { viewModel.setStep(row.step, it, row.on) },
                )
            }
        }
    }
    HorizontalDivider()
}
