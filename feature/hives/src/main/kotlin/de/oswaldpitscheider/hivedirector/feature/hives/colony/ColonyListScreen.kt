package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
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
 * colonies, the start of the area "Colonies" (LO-14).
 */
@Composable
internal fun ColonyListScreen(
    onAdd: () -> Unit,
    /** HM-46: the colony tapped and the list it was tapped in, to swipe through. */
    onOpen: (UUID, ColonyScope) -> Unit,
    /** WA-08 to WA-10, WA-19: what is done with selected colonies, in every colony list. */
    selecting: SelectingActions,
    /** WA-12: migrates the hives of an apiary or of the selected colonies. */
    onMigrate: (MigrateSource) -> Unit,
    apiaryId: UUID? = null,
    onBack: (() -> Unit)? = null,
    /** LF-17: edits the apiary; only for the colonies of one apiary. */
    onEditApiary: (() -> Unit)? = null,
    /** WA-21: the open tasks of the apiary above its colonies, from another feature. */
    apiaryTasks: @Composable () -> Unit = {},
    /** AC-07: the contact of the apiary with call and copy, above the search. */
    apiaryContact: @Composable () -> Unit = {},
    /** LO-05: the switch "Colonies | Apiaries" of the area Bees, from `:app`; only on the list of all colonies. */
    beesSwitch: @Composable () -> Unit = {},
    viewModel: ColonyListViewModel = hiltViewModel(key = "colonies/$apiaryId"),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(apiaryId) { if (apiaryId != null) viewModel.showApiary(apiaryId) }
    val title = state.apiaries.firstOrNull { it.first == apiaryId }?.second ?: stringResource(R.string.hives_colonies)
    val selected = state.selected
    val inSelection = selected.isNotEmpty()
    BackHandler(enabled = inSelection, onBack = viewModel::clearSelection)
    val navigate = rememberNavigate()
    ReadableScaffold(
        topBar = {
            if (inSelection) {
                AppTopBar(pluralStringResource(R.plurals.hives_selected, selected.size, selected.size), onBack = viewModel::clearSelection) {
                    // LF-21: deletes the selected colonies after one question.
                    IconButton(onClick = viewModel::requestDelete) {
                        Icon(painterResource(UiR.drawable.ic_delete), stringResource(UiR.string.core_ui_delete))
                    }
                }
            } else AppTopBar(title, onBack) {
                // AL-10: only an apiary with coordinates can be navigated to.
                state.navigateLink?.let { link ->
                    IconButton(onClick = { navigate(link) }) { Icon(painterResource(UiR.drawable.ic_directions), stringResource(R.string.hives_navigate)) }
                }
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.hives_colony_add))
                }
                ColonyListMenu(apiaryId, selecting, onEditApiary, onMigrate, onSelectAll = viewModel::selectAll)
            }
        },
    ) { padding ->
        if (state.confirmingDelete) {
            ConfirmDeleteDialog(
                title = pluralStringResource(R.plurals.hives_delete_colonies_title, selected.size, selected.size),
                text = stringResource(R.string.hives_delete_colonies_text),
                onConfirm = viewModel::confirmDelete,
                onDismiss = viewModel::dismissDelete,
            )
        }
        Column(Modifier.padding(padding)) {
            if (apiaryId == null && !inSelection) beesSwitch()
            if (!inSelection) apiaryContact()
            FilterChips(state.filter, apiaryId != null, viewModel::setFilter)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.todayProgress?.let { TodayProgressText(it) }
                if (inSelection) {
                    SelectionBar(
                        onTreat = { selecting.treat(selected) },
                        onTask = { selecting.task(selected) },
                        onTemplate = { selecting.template(selected) },
                        onMigrate = { onMigrate(MigrateSource.Colonies(selected)) },
                    )
                }
                SearchField(state.query, viewModel::setQuery)
                if (apiaryId == null) ApiaryFilterField(state.apiaries, state.apiaryId, viewModel::setApiary)
            }
            StateContent(
                state = state.content,
                empty = {
                    val filtered = state.query.isNotBlank() || (apiaryId == null && state.apiaryId != null)
                    // WA-21: the tasks of an apiary stay in view when it has no colonies.
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { apiaryTasks() }
                        EmptyMessage(stringResource(if (filtered) UiR.string.core_ui_no_matches else R.string.hives_colonies_empty))
                    }
                },
            ) { groups ->
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    groups.forEachIndexed { index, group ->
                        item(key = group.apiaryName ?: "") {
                            // WA-21: the tasks of the apiary above its colonies, in the first item, so that without tasks
                            // the list keeps its spacing.
                            Column {
                                if (index == 0) apiaryTasks()
                                ApiaryHeader(group.apiaryName ?: stringResource(R.string.hives_group_no_apiary))
                            }
                        }
                        items(group.colonies, key = { it.id }) { colony ->
                            // WA-08, WA-19, LF-19: a long press starts selecting; while selecting, a tap selects.
                            val toggle = { viewModel.toggleSelection(colony.id) }
                            ColonyCard(
                                colony = colony,
                                selected = colony.id in selected,
                                onClick = { if (inSelection) toggle() else onOpen(colony.id, ColonyScope.of(state.filter, apiaryId ?: state.apiaryId)) },
                                onLongClick = toggle,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** LF-04, WA-07: active, all and, at an apiary, the colonies still open today. */
@Composable
private fun FilterChips(current: ColonyFilter, atApiary: Boolean, onSelect: (ColonyFilter) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ColonyFilter.entries.filter { it != ColonyFilter.OPEN_TODAY || atApiary }.forEach { filter ->
            FilterChip(selected = current == filter, onClick = { onSelect(filter) }, label = { Text(stringResource(filter.label())) })
        }
    }
}

private fun ColonyFilter.label(): Int = when (this) {
    ColonyFilter.ACTIVE -> R.string.hives_filter_active
    ColonyFilter.ALL -> R.string.hives_filter_all
    ColonyFilter.OPEN_TODAY -> R.string.hives_filter_open_today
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
