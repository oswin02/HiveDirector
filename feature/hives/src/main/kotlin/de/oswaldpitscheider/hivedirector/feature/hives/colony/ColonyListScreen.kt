package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryFilterField
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteChip
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import de.oswaldpitscheider.hivedirector.core.ui.component.QueenBadge
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.rememberNavigate
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateSource
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/**
 * Colony cards grouped by apiary, filtered by status (LF-04), searched and filtered by apiary (LO-06).
 * With [apiaryId] it shows the colonies of that apiary, reached from the apiary overview (LO-04); without it, all
 * colonies. [onApiaries] and [onHives] lead to the apiaries and the hives when the list is the start of "Apiaries" (LO-05).
 */
@Composable
internal fun ColonyListScreen(
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    apiaryId: UUID? = null,
    onBack: (() -> Unit)? = null,
    onEditApiary: (() -> Unit)? = null,
    onHives: (() -> Unit)? = null,
    onApiaries: (() -> Unit)? = null,
    /** WA-05: only for the colonies of one apiary. */
    /** WA-08 to WA-10: only for the colonies of one apiary. */
    selecting: SelectingActions? = null,
    /** WA-12: migrates the whole apiary or the hives of the selected colonies; only for the colonies of one apiary. */
    onMigrate: ((MigrateSource) -> Unit)? = null,
    viewModel: ColonyListViewModel = hiltViewModel(key = "colonies/$apiaryId"),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(apiaryId) { if (apiaryId != null) viewModel.setApiary(apiaryId) }
    val title = state.apiaries.firstOrNull { it.first == apiaryId }?.second ?: stringResource(R.string.hives_colonies)
    val selected = state.selected
    val inSelection = apiaryId != null && selecting != null && selected.isNotEmpty()
    BackHandler(enabled = inSelection, onBack = viewModel::clearSelection)
    ReadableScaffold(
        topBar = {
            if (inSelection) {
                AppTopBar(stringResource(R.string.hives_selected, selected.size), onBack = viewModel::clearSelection)
            } else AppTopBar(title, onBack) {
                onEditApiary?.let { edit ->
                    IconButton(onClick = edit) { Icon(painterResource(UiR.drawable.ic_edit), stringResource(R.string.hives_apiary_edit)) }
                }
                onApiaries?.let { apiaries ->
                    IconButton(onClick = apiaries) { Icon(painterResource(UiR.drawable.ic_location_on), stringResource(R.string.hives_apiaries)) }
                }
                onHives?.let { hives ->
                    IconButton(onClick = hives) { Icon(painterResource(UiR.drawable.ic_hive), stringResource(R.string.hives_hives)) }
                }
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_colony_add))
                }
            }
        },
    ) { padding ->
        val navigate = rememberNavigate()
        Column(Modifier.padding(padding)) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.filter == ColonyFilter.ACTIVE,
                    onClick = { viewModel.setFilter(ColonyFilter.ACTIVE) },
                    label = { Text(stringResource(R.string.hives_filter_active)) },
                )
                FilterChip(
                    selected = state.filter == ColonyFilter.ALL,
                    onClick = { viewModel.setFilter(ColonyFilter.ALL) },
                    label = { Text(stringResource(R.string.hives_filter_all)) },
                )
                // WA-07: only at an apiary.
                if (apiaryId != null) {
                    FilterChip(
                        selected = state.filter == ColonyFilter.OPEN_TODAY,
                        onClick = { viewModel.setFilter(ColonyFilter.OPEN_TODAY) },
                        label = { Text(stringResource(R.string.hives_filter_open_today)) },
                    )
                }
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // WA-06: what is done today at this apiary.
                state.todayProgress?.let { progress ->
                    Text(
                        stringResource(R.string.hives_today_progress, progress.inspected, progress.of),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!inSelection && apiaryId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        onMigrate?.let { migrate ->
                            OutlinedButton(onClick = { migrate(MigrateSource.Apiary(apiaryId)) }, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.hives_migrate))
                            }
                        }
                    }
                    // AL-10: only an apiary with coordinates can be navigated to.
                    state.navigateLink?.let { link ->
                        OutlinedButton(onClick = { navigate(link) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.hives_navigate))
                        }
                    }
                }
                if (apiaryId != null && selecting != null) {
                    SelectionBar(
                        inSelection = inSelection,
                        onAll = { viewModel.selectAllActive(apiaryId) },
                        onScan = { selecting.scan(apiaryId) },
                        onTreat = { selecting.treat(selected) },
                        onTask = { selecting.task(selected) },
                        onTemplate = { selecting.template(selected) },
                        onScanWithTemplate = selecting.scanWithTemplate,
                        onMigrate = onMigrate?.let { migrate -> { migrate(MigrateSource.Colonies(selected)) } },
                    )
                }
                SearchField(state.query, viewModel::setQuery)
                if (apiaryId == null) ApiaryFilterField(state.apiaries, state.apiaryId, viewModel::setApiary)
            }
            StateContent(
                state = state.content,
                empty = {
                    val filtered = state.query.isNotBlank() || (apiaryId == null && state.apiaryId != null)
                    EmptyMessage(stringResource(if (filtered) UiR.string.core_ui_no_matches else R.string.hives_colonies_empty))
                },
            ) { groups ->
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    groups.forEach { group ->
                        item(key = group.apiaryName ?: "") { ApiaryHeader(group.apiaryName ?: stringResource(R.string.hives_group_no_apiary)) }
                        items(group.colonies, key = { it.id }) { colony ->
                            // WA-08: at an apiary, a long press starts selecting; while selecting, a tap selects.
                            val toggle = if (apiaryId != null && selecting != null) ({ viewModel.toggleSelection(apiaryId, colony.id) }) else null
                            ColonyCard(
                                colony = colony,
                                selected = colony.id in selected,
                                onClick = { if (inSelection && toggle != null) toggle() else onOpen(colony.id) },
                                onLongClick = toggle,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** LF-04: the apiary of a group of colonies, with an icon. */
@Composable
private fun ApiaryHeader(name: String) {
    Row(Modifier.padding(top = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(UiR.drawable.ic_hive), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
}

/** What the colony list of an apiary does with selected colonies (WA-08 to WA-10); the screens belong to other features. */
class SelectingActions(
    val scan: (apiaryId: UUID) -> Unit,
    val treat: (colonyIds: List<UUID>) -> Unit,
    val task: (colonyIds: List<UUID>) -> Unit,
    /** TP-20: one record of a template for each of the colonies. */
    val template: (colonyIds: List<UUID>) -> Unit,
    /** TP-21: scans hive after hive and gives each colony a record of a template. */
    val scanWithTemplate: () -> Unit,
)

/** WA-08: select all active colonies or by scanning; with a selection, treat them, give them a task or migrate them. */
@Composable
private fun SelectionBar(
    inSelection: Boolean,
    onAll: () -> Unit,
    onScan: () -> Unit,
    onTreat: () -> Unit,
    onTask: () -> Unit,
    onTemplate: () -> Unit,
    onScanWithTemplate: () -> Unit,
    onMigrate: (() -> Unit)?,
) {
    if (inSelection) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onTreat, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_treat)) }
            Button(onClick = onTask, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_task)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onTemplate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_template)) }
            onMigrate?.let { Button(onClick = it, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_migrate)) } }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onAll, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_all)) }
        OutlinedButton(onClick = onScan, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_scan)) }
    }
    OutlinedButton(onClick = onScanWithTemplate, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.hives_scan_with_template)) }
}

/** LF-03 to LF-05: queen badge, name, hive, latest inspection, strength and notes; WA-08: marked when selected. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ColonyCard(colony: ColonyListItem, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val hive = colony.hiveName ?: stringResource(R.string.hives_colony_no_hive)
    val status = stringResource(colony.status.label())
    val select = stringResource(R.string.hives_selection_select)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardDefaults.shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = select)
            .semantics { this.selected = selected },
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QueenBadge(colony.queenYear)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(colonyLabel(colony.name), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (colony.status == ColonyStatus.ACTIVE) hive else "$hive · $status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // WA-05: an inspection dated today.
                if (colony.inspectedToday) {
                    Icon(
                        painterResource(UiR.drawable.ic_check),
                        stringResource(R.string.hives_inspected_today),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Caption(stringResource(R.string.hives_latest_inspection))
                    Text(inspectionAgeText(colony.inspectionAge), style = MaterialTheme.typography.bodyMedium)
                }
                colony.strength?.let { strength ->
                    Column(Modifier.weight(1f)) {
                        Caption(stringResource(R.string.hives_strength))
                        Spacer(Modifier.height(6.dp))
                        StrengthBar(strength)
                    }
                }
            }
            if (colony.notes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    colony.notes.forEach { note -> ColonyNoteChip(note) }
                }
            }
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** LF-04: strength 1–5 as a bar of 5 steps. */
@Composable
private fun StrengthBar(strength: Int) {
    LinearProgressIndicator(
        progress = { strength / Scale1to5.RANGE.last.toFloat() },
        modifier = Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = "$strength / ${Scale1to5.RANGE.last}" },
        drawStopIndicator = {},
    )
}

@Composable
private fun inspectionAgeText(age: InspectionAge): String = when (age.unit) {
    InspectionAge.Unit.NONE -> stringResource(R.string.hives_inspection_none)
    InspectionAge.Unit.TODAY -> stringResource(R.string.hives_inspection_today)
    InspectionAge.Unit.YESTERDAY -> stringResource(R.string.hives_inspection_yesterday)
    InspectionAge.Unit.DAYS -> pluralStringResource(R.plurals.hives_inspection_days_ago, age.count, age.count)
    InspectionAge.Unit.WEEKS -> pluralStringResource(R.plurals.hives_inspection_weeks_ago, age.count, age.count)
    InspectionAge.Unit.MONTHS -> pluralStringResource(R.plurals.hives_inspection_months_ago, age.count, age.count)
}

/** LF-05: error colours for what needs action, tertiary for what comes soon. */
@Composable
private fun ColonyNoteChip(note: ColonyNote) {
    val dates = rememberDateFormatter()
    when (note) {
        is ColonyNote.Withdrawal -> NoteChip(stringResource(R.string.hives_note_withdrawal, dates.format(note.until)), NoteTone.ERROR)
        ColonyNote.InspectionOverdue -> NoteChip(stringResource(R.string.hives_note_overdue), NoteTone.ERROR)
        is ColonyNote.InspectionSoon -> NoteChip(
            if (note.inDays == 0) stringResource(R.string.hives_note_today) else pluralStringResource(R.plurals.hives_note_soon, note.inDays, note.inDays),
            NoteTone.TERTIARY,
        )
    }
}
