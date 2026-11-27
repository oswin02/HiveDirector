package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryFilterField
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.MenuEntry
import de.oswaldpitscheider.hivedirector.core.ui.component.MoreMenu
import de.oswaldpitscheider.hivedirector.core.ui.component.NoteChip
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.colors
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.permission.NotificationPermissionCard
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Start screen of the Due tab, grouped by urgency (RM-21, RM-37, LF-06, LF-07). */
@Composable
internal fun DueOverviewScreen(
    dueSwitch: @Composable () -> Unit,
    onAdd: () -> Unit,
    onOpenColony: (UUID) -> Unit,
    onOpenTask: (UUID) -> Unit,
    onOpenAssessment: (colonyId: UUID, assessmentId: UUID) -> Unit,
    onShowAllDone: () -> Unit,
    viewModel: DueOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var periodOpen by remember { mutableStateOf(false) }
    // RM-46: the display period of this device.
    if (periodOpen) {
        DisplayPeriodDialog(state.dueAheadDays, state.doneDays, viewModel::setDueAheadDays, viewModel::setDoneDays) { periodOpen = false }
    }
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.reminders_due_title)) {
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.reminders_task_add))
                }
                // RM-44, RM-46: rarely used, so in the menu; when the reminders are off, the card below offers switching on.
                val entries = listOfNotNull(
                    MenuEntry(stringResource(R.string.reminders_display_period)) { periodOpen = true },
                    MenuEntry(stringResource(R.string.reminders_inspection_reminders_off_action)) { viewModel.setInspectionReminders(false) }
                        .takeIf { state.inspectionReminders },
                )
                MoreMenu(entries)
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val dates = rememberDateFormatter()
        val locale = LocalConfiguration.current.locales[0]
        // The bottom padding keeps the last row clear of the scan button.
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            // CA-06: the switch "Overview | Calendar".
            item { dueSwitch() }
            // RM-32, RM-33: explained before Android asks; without the permissions the list still works.
            item { NotificationPermissionCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            // RM-44: says why no inspections are listed.
            if (!state.inspectionReminders) {
                item { InspectionRemindersOffCard { viewModel.setInspectionReminders(true) } }
            }
            // LO-10: only with more than one apiary.
            item { Box(Modifier.padding(horizontal = 16.dp)) { ApiaryFilterField(state.apiaries, state.apiaryId, viewModel::setApiary) } }
            // WA-04: only once there are people.
            if (state.canLimitToMine) {
                item {
                    FilterChip(
                        selected = state.onlyMine,
                        onClick = { viewModel.setOnlyMine(!state.onlyMine) },
                        label = { Text(stringResource(R.string.reminders_due_only_mine)) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (state.due.isEmpty()) item { EmptyMessage(stringResource(R.string.reminders_due_empty)) }
            state.groups.forEach { group ->
                item(key = "group/${group.group}") { GroupHeader(group.group, group.count) }
                group.entries.forEach { entry ->
                    when (entry) {
                        is DueEntry.Single -> item(key = entry.key) {
                            DueItemCard(entry.row, group.group, dueChipDate(entry.date, locale), onOpenColony, onOpenTask, onOpenAssessment, viewModel)
                        }
                        is DueEntry.ApiaryItems -> {
                            item(key = entry.key) {
                                ApiaryItemsCard(entry, group.group, dueChipDate(entry.date, locale)) { viewModel.toggle(entry.key) }
                            }
                            if (entry.expanded) {
                                // RM-43: all due inspections of the apiary at once.
                                if (entry.kind == DueKind.INSPECTION && entry.rows.any { it.canSkip }) {
                                    item(key = entry.key + "/skip") {
                                        TextButton(
                                            onClick = { viewModel.skipInspections(entry.rows.mapNotNull { it.colonyId }) },
                                            modifier = Modifier.padding(start = 24.dp),
                                        ) { Text(stringResource(R.string.reminders_due_skip_all_inspections)) }
                                    }
                                }
                                items(entry.rows, key = { it.key }) { row ->
                                    Box(Modifier.padding(start = 24.dp)) {
                                        DueItemCard(row, group.group, dueChipDate(row.date, locale), onOpenColony, onOpenTask, onOpenAssessment, viewModel)
                                    }
                                }
                            }
                        }
                        is DueEntry.Tasks -> {
                            item(key = entry.key) {
                                TasksCard(entry, group.group, dueChipDate(entry.date, locale)) { viewModel.toggle(entry.key) }
                            }
                            if (entry.expanded) {
                                item(key = entry.key + "/all") {
                                    TextButton(
                                        onClick = { viewModel.setDone(entry.rows.mapNotNull { it.taskId }, true) },
                                        modifier = Modifier.padding(start = 24.dp),
                                    ) { Text(stringResource(R.string.reminders_mark_all_done)) }
                                }
                                // Inside the row each task names its colony.
                                items(entry.rows, key = { it.key }) { row ->
                                    Box(Modifier.padding(start = 24.dp)) {
                                        DueItemCard(row.copy(title = colonyLabel(row.colonyName), colonyName = null, personName = null), group.group, dueChipDate(row.date, locale), onOpenColony, onOpenTask, onOpenAssessment, viewModel)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // RM-47: says how many items lie beyond the look-ahead and shows them all.
            if (state.hiddenAhead > 0) {
                item {
                    TextButton(onClick = { viewModel.setDueAheadDays(null) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(pluralStringResource(R.plurals.reminders_due_hidden_ahead, state.hiddenAhead, state.hiddenAhead))
                    }
                }
            }
            if (state.done.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.reminders_due_done),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
            }
            doneItems(state.done, onOpenTask, onReopen = { viewModel.setDone(it, false) }, onToggle = viewModel::toggle)
            // WA-16: older done tasks are one tap away.
            if (state.moreDone) {
                item { ShowAllButton(onShowAllDone, Modifier.padding(horizontal = 8.dp), stringResource(R.string.reminders_due_show_all_done)) }
            }
        }
    }
}

/** LF-06: the name of a group with its number of items (LO-09); overdue in the error colour. */
@Composable
private fun GroupHeader(group: DueGroup, count: Int) {
    val (text, colour) = when (group) {
        DueGroup.OVERDUE -> R.string.reminders_group_overdue to MaterialTheme.colorScheme.error
        DueGroup.THIS_WEEK -> R.string.reminders_group_this_week to MaterialTheme.colorScheme.onSurfaceVariant
        DueGroup.LATER -> R.string.reminders_group_later to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        stringResource(text) + " · " + count,
        style = MaterialTheme.typography.titleSmall,
        color = colour,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun DueItemCard(
    row: DueRow,
    group: DueGroup,
    date: String,
    onOpenColony: (UUID) -> Unit,
    onOpenTask: (UUID) -> Unit,
    onOpenAssessment: (colonyId: UUID, assessmentId: UUID) -> Unit,
    viewModel: DueOverviewViewModel,
) {
    DueItemCard(
        row = row,
        group = group,
        date = date,
        onClick = {
            when {
                row.taskId != null -> onOpenTask(row.taskId)
                // RM-40: an open out-wintering opens its assessment.
                row.assessmentId != null && row.colonyId != null -> onOpenAssessment(row.colonyId, row.assessmentId)
                else -> row.colonyId?.let(onOpenColony)
            }
        },
        onDone = row.taskId?.let { id -> { viewModel.setDone(id, true) } },
        onSkip = row.colonyId?.takeIf { row.canSkip }?.let { id -> { viewModel.skipInspections(listOf(id)) } },
    )
}

/** WA-17: open tasks for several colonies of one apiary in one row; a tap shows or hides the single tasks. */
@Composable
private fun TasksCard(entry: DueEntry.Tasks, group: DueGroup, date: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KindIcon(DueKind.TASK, group)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                val colonies = pluralStringResource(R.plurals.reminders_task_group_colonies, entry.rows.size, entry.rows.size)
                Text(
                    listOfNotNull(entry.apiaryName, colonies, entry.rows.first().personName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            NoteChip(date, group.tone)
        }
    }
}

/** LO-09: the items of one kind due at one apiary in one group; a tap shows or hides its colonies. */
@Composable
private fun ApiaryItemsCard(entry: DueEntry.ApiaryItems, group: DueGroup, date: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KindIcon(entry.kind, group)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.apiaryName ?: stringResource(R.string.reminders_due_no_apiary), style = MaterialTheme.typography.bodyLarge)
                Text(
                    pluralStringResource(
                        when (entry.kind) {
                            DueKind.OUT_WINTERING -> R.plurals.reminders_due_apiary_out_winterings
                            DueKind.WITHDRAWAL -> R.plurals.reminders_due_apiary_withdrawals
                            else -> R.plurals.reminders_due_apiary_inspections
                        },
                        entry.rows.size,
                        entry.rows.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            NoteChip(date, group.tone)
        }
    }
}

/**
 * LF-07: one due item as a card with an icon for its kind and its date as a chip. A task has its
 * "mark done" box in place of the icon (RM-21).
 */
@Composable
private fun DueItemCard(row: DueRow, group: DueGroup, date: String, onClick: () -> Unit, onDone: (() -> Unit)?, onSkip: (() -> Unit)? = null) {
    val headline = when (row.kind) {
        DueKind.INSPECTION -> stringResource(R.string.reminders_due_inspection, colonyLabel(row.title))
        DueKind.WITHDRAWAL -> stringResource(R.string.reminders_due_withdrawal, row.title.orEmpty())
        DueKind.OUT_WINTERING -> stringResource(R.string.reminders_due_out_wintering, row.year ?: 0)
        DueKind.TASK -> row.title.orEmpty()
    }
    // The inspection names the colony in its headline already. WA-03, HV-30: a task names its apiary or container and person.
    val subject = row.colonyName?.takeIf { row.kind != DueKind.INSPECTION } ?: row.apiaryName ?: row.container?.let { containerText(it) }
    val colony = listOfNotNull(subject, row.personName)
        .joinToString(" · ").ifEmpty { null }
    val markDone = stringResource(R.string.reminders_mark_done)
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onDone != null) {
                Checkbox(checked = false, onCheckedChange = { onDone() }, modifier = Modifier.semantics { contentDescription = markDone })
            } else {
                KindIcon(row.kind, group)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(headline, style = MaterialTheme.typography.bodyLarge)
                colony?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.width(8.dp))
            NoteChip(date, group.tone)
            // RM-42: the one further action of an inspection that is due: skip it without recording one.
            if (onSkip != null) {
                IconButton(onClick = onSkip) { Icon(painterResource(UiR.drawable.ic_close), stringResource(R.string.reminders_due_skip_inspection)) }
            }
        }
    }
}

/** RM-44: shown instead of the inspections while the device switch is off. */
@Composable
private fun InspectionRemindersOffCard(onSwitchOn: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.reminders_inspection_reminders_off_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.reminders_inspection_reminders_off_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onSwitchOn) { Text(stringResource(R.string.reminders_inspection_reminders_switch_on)) }
        }
    }
}

/** LF-07: the kind of a due item: an inspection of a colony or the end of a withdrawal period. */
@Composable
private fun KindIcon(kind: DueKind, group: DueGroup) {
    val icon = if (kind == DueKind.INSPECTION) UiR.drawable.ic_emoji_nature else UiR.drawable.ic_hive
    val (container, content) = group.tone.colors()
    Box(Modifier.padding(6.dp).size(36.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, tint = content, modifier = Modifier.size(20.dp))
    }
}

/** RM-46: how many days ahead and how many days of done tasks the overview shows on this device. */
@Composable
private fun DisplayPeriodDialog(
    aheadDays: Int?,
    doneDays: Int,
    onAhead: (Int?) -> Unit,
    onDone: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val days = listOf(7, 14, 30, 90)
    NoticeDialog(onDismiss, stringResource(R.string.reminders_display_period)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DropdownField(
                label = stringResource(R.string.reminders_display_ahead),
                options = days.map<Int, Pair<Int?, String>> { it to pluralStringResource(R.plurals.reminders_display_days, it, it) } +
                    (null to stringResource(R.string.reminders_display_all)),
                selected = aheadDays,
                onSelect = onAhead,
            )
            DropdownField(
                label = stringResource(R.string.reminders_display_done),
                options = days.map { it to pluralStringResource(R.plurals.reminders_display_days, it, it) },
                selected = doneDays,
                onSelect = onDone,
            )
        }
    }
}
