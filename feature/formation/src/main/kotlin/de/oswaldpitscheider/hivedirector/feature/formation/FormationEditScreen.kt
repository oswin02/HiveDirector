package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.ui.component.hiveChoiceName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.repository.MergeQueen
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.hiveTypeText
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import java.util.UUID

/** CF-02, CF-04 to CF-06: forms a colony as a split, a swarm caught, a purchase or a package. */
@Composable
internal fun FormationEditScreen(
    motherId: UUID?,
    onClose: () -> Unit,
    viewModel: FormationEditViewModel = hiltViewModel<FormationEditViewModel, FormationEditViewModel.Factory>(
        key = "formation/$motherId",
        creationCallback = { it.create(motherId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val form = state.form
    @Composable fun error(field: FormationField) = state.errors[field]?.let { stringResource(it.message()) }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.formation_title), onBack = onClose) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DropdownField(
                label = stringResource(R.string.formation_kind),
                options = FormKinds.map { it to stringResource(it.label()) },
                selected = form.kind,
                onSelect = { viewModel.update(form.copy(kind = it)) },
            )
            Text(stringResource(form.kind.info()), style = MaterialTheme.typography.bodyMedium)
            DateField(
                label = stringResource(R.string.formation_date),
                date = form.date,
                error = error(FormationField.DATE),
                onPick = { viewModel.update(form.copy(date = it)) },
                latest = state.today,
            )
            if (state.isMerge) {
                PickerField(
                    label = stringResource(R.string.formation_merge_staying),
                    options = listOf<Pair<UUID?, String>>(null to "") + state.mergeable.map { it.id to it.name },
                    selected = form.stayingId,
                    onSelect = { viewModel.update(form.copy(stayingId = it)) },
                    error = error(FormationField.STAYING),
                )
            }
            if (state.asksMother) {
                PickerField(
                    label = stringResource(
                        when {
                            state.isMerge -> R.string.formation_merge_merged
                            state.requiresMother -> R.string.formation_mother
                            else -> R.string.formation_mother_optional
                        },
                    ),
                    options = listOf<Pair<UUID?, String>>(null to if (state.requiresMother) "" else stringResource(R.string.formation_mother_none)) +
                        state.mothers.map { it.id to it.name },
                    selected = form.motherId,
                    onSelect = { viewModel.update(form.copy(motherId = it)) },
                    error = error(FormationField.MOTHER),
                )
            }
            if (state.asksFrames) {
                FormTextField(stringResource(R.string.formation_brood_frames), form.broodFrames, { viewModel.update(form.copy(broodFrames = it)) }, error = error(FormationField.FRAMES), wholeNumber = true, hint = stringResource(R.string.formation_frames_hint))
                FormTextField(stringResource(R.string.formation_food_frames), form.foodFrames, { viewModel.update(form.copy(foodFrames = it)) }, error = error(FormationField.FRAMES), wholeNumber = true)
            }
            if (state.asksSource) {
                FormTextField(stringResource(R.string.formation_source), form.source, { viewModel.update(form.copy(source = it)) }, error = error(FormationField.SOURCE), maxLength = 60)
            }
            if (state.asksName) FormTextField(stringResource(R.string.formation_colony_name), form.colonyName, { viewModel.update(form.copy(colonyName = it)) })

            if (state.asksMergeQueen) {
                Text(stringResource(R.string.formation_merge_queen_title), style = MaterialTheme.typography.titleMedium)
                DropdownField(
                    label = stringResource(R.string.formation_merge_queen),
                    options = listOf(
                        MergeQueen.OF_STAYING to stringResource(R.string.formation_merge_queen_of, state.stayingQueen?.let { queenText(it.year, it.number) }.orEmpty(), state.mergeable.firstOrNull { it.id == form.stayingId }?.name.orEmpty()),
                        MergeQueen.OF_MERGED to stringResource(R.string.formation_merge_queen_of, state.mergedQueen?.let { queenText(it.year, it.number) }.orEmpty(), state.mergeable.firstOrNull { it.id == form.motherId }?.name.orEmpty()),
                    ),
                    selected = form.mergeQueen,
                    onSelect = { viewModel.update(form.copy(mergeQueen = it)) },
                )
            }

            if (state.asksHive) {
                Text(stringResource(R.string.formation_hive_title), style = MaterialTheme.typography.titleMedium)
                DropdownField(
                    label = stringResource(R.string.formation_hive_mode),
                    options = listOf(HiveMode.NEW to stringResource(R.string.formation_hive_new), HiveMode.EXISTING to stringResource(R.string.formation_hive_existing)),
                    selected = form.hiveMode,
                    onSelect = { viewModel.update(form.copy(hiveMode = it)) },
                )
                when (form.hiveMode) {
                    HiveMode.EXISTING -> if (state.freeHives.isEmpty()) {
                        Text(stringResource(R.string.formation_hive_none_free), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        PickerField(
                            label = stringResource(R.string.formation_hive_choose),
                            options = listOf<Pair<UUID?, String>>(null to "") + state.freeHives.map { it.id to hiveChoiceName(it.name, it.matingNucOf) },
                            selected = form.hiveId,
                            onSelect = { viewModel.update(form.copy(hiveId = it)) },
                            error = error(FormationField.HIVE),
                        )
                    }
                    HiveMode.NEW -> {
                        FormTextField(stringResource(R.string.formation_hive_number), form.newHiveNumber, { viewModel.update(form.copy(newHiveNumber = it)) }, error = error(FormationField.HIVE_NUMBER))
                        DropdownField(
                            label = stringResource(R.string.formation_hive_type),
                            options = state.hiveTypes.map { it to hiveTypeText(it) },
                            selected = form.newHiveType,
                            onSelect = { viewModel.update(form.copy(newHiveType = it)) },
                        )
                        ApiaryPickerField(
                            label = stringResource(R.string.formation_hive_apiary),
                            options = listOf<Pair<UUID?, String>>(null to "") + state.apiaries.map { it.id to it.name },
                            selected = form.newHiveApiaryId,
                            onSelect = { viewModel.update(form.copy(newHiveApiaryId = it)) },
                        )
                    }
            }

            }
            if (state.asksQueen) {
                Text(stringResource(R.string.formation_queen_title), style = MaterialTheme.typography.titleMedium)
                DropdownField(
                    label = stringResource(R.string.formation_queen_given),
                    options = listOf(
                        QueenGiven.NONE to stringResource(R.string.formation_queen_none),
                        QueenGiven.CELL to stringResource(R.string.formation_queen_cell),
                        QueenGiven.QUEEN to stringResource(R.string.formation_queen_queen),
                    ),
                    selected = form.queenGiven,
                    onSelect = { viewModel.update(form.copy(queenGiven = it)) },
                )
                if (state.asksSeries) {
                    val dates = rememberDateFormatter()
                    PickerField(
                        label = stringResource(R.string.formation_rearing_series),
                        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.formation_rearing_series_none)) +
                            state.series.map { it.id to stringResource(R.string.formation_rearing_series_choice, it.name, dates.format(it.graftDate)) },
                        selected = form.rearingSeriesId,
                        onSelect = { viewModel.update(form.copy(rearingSeriesId = it)) },
                        error = error(FormationField.SERIES),
                    )
                }
                if (form.queenGiven == QueenGiven.QUEEN) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Switch(checked = form.newQueen, onCheckedChange = { viewModel.update(form.copy(newQueen = it)) })
                        Text(stringResource(R.string.formation_queen_new))
                    }
                    if (form.newQueen) {
                        FormTextField(stringResource(R.string.formation_queen_year), form.newQueenYear, { viewModel.update(form.copy(newQueenYear = it)) }, error = error(FormationField.NEW_QUEEN), wholeNumber = true)
                        FormTextField(stringResource(R.string.formation_queen_number), form.newQueenNumber, { viewModel.update(form.copy(newQueenNumber = it)) })
                    } else if (state.freeQueens.isEmpty()) {
                        Text(stringResource(R.string.formation_queen_none_free), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        PickerField(
                            label = stringResource(R.string.formation_queen_choose),
                            options = listOf<Pair<UUID?, String>>(null to "") + state.freeQueens.map { it.id to queenText(it.year, it.number) },
                            selected = form.queenId,
                            onSelect = { viewModel.update(form.copy(queenId = it)) },
                            error = error(FormationField.QUEEN),
                        )
                    }
            }

            }
            SwitchRow(stringResource(R.string.formation_follow_ups), form.followUps, { viewModel.update(form.copy(followUps = it)) })
            FormTextField(stringResource(R.string.formation_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(onSave = viewModel::save)
        }
    }
}
