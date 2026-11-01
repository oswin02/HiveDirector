package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.permission.NotificationPermissionCard
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Start screen of the Due tab (RM-21, RM-37). */
@Composable
internal fun DueOverviewScreen(
    onAdd: () -> Unit,
    onOpenColony: (UUID) -> Unit,
    onOpenReminder: (UUID) -> Unit,
    viewModel: DueOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.reminders_due_title)) {
                IconButton(onClick = onAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.reminders_reminder_add))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        val dates = rememberDateFormatter()
        // The bottom padding keeps the last row clear of the scan button.
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            // RM-32, RM-33: explained before Android asks; without the permissions the list still works.
            item { NotificationPermissionCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            if (state.due.isEmpty()) item { EmptyMessage(stringResource(R.string.reminders_due_empty)) }
            items(state.due, key = { it.key }) { row ->
                DueItemRow(
                    row = row,
                    date = dates.format(row.date),
                    onClick = {
                        if (row.reminderId != null) onOpenReminder(row.reminderId) else row.colonyId?.let(onOpenColony)
                    },
                    onDone = row.reminderId?.let { id -> { viewModel.setDone(id, true) } },
                )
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
            items(state.done, key = { "done/${it.id}" }) { row ->
                val reopen = stringResource(R.string.reminders_mark_open)
                ListItem(
                    leadingContent = {
                        Checkbox(
                            checked = true,
                            onCheckedChange = { viewModel.setDone(row.id, false) },
                            modifier = Modifier.semantics { contentDescription = reopen },
                        )
                    },
                    headlineContent = { Text(row.title) },
                    supportingContent = { Text(dates.format(row.dueDate)) },
                    modifier = Modifier.clickable { onOpenReminder(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun DueItemRow(row: DueRow, date: String, onClick: () -> Unit, onDone: (() -> Unit)?) {
    val headline = when (row.kind) {
        DueKind.INSPECTION -> stringResource(R.string.reminders_due_inspection, row.title)
        DueKind.WITHDRAWAL -> stringResource(R.string.reminders_due_withdrawal, row.title)
        DueKind.REMINDER -> row.title
    }
    val day = if (row.overdue) stringResource(R.string.reminders_due_overdue, date) else date
    // The inspection names the colony in its headline already.
    val colony = row.colonyName?.takeIf { row.kind != DueKind.INSPECTION }
    val markDone = stringResource(R.string.reminders_mark_done)
    ListItem(
        leadingContent = onDone?.let {
            {
                Checkbox(checked = false, onCheckedChange = { onDone() }, modifier = Modifier.semantics { contentDescription = markDone })
            }
        },
        headlineContent = { Text(headline) },
        supportingContent = {
            Text(
                listOfNotNull(colony, day).joinToString(" · "),
                color = if (row.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}
