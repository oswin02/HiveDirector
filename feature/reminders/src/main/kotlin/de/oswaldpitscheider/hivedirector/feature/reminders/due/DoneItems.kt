package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import java.util.UUID

/**
 * RM-21, WA-16, WA-17: the done tasks, a group as one row that a tap opens; each task can be opened or marked open
 * again, a group also all at once. Shared by the due overview and the list of all done tasks.
 */
internal fun LazyListScope.doneItems(
    entries: List<DoneEntry>,
    onOpenTask: (UUID) -> Unit,
    onReopen: (List<UUID>) -> Unit,
    onToggle: (String) -> Unit,
) {
    entries.forEach { entry ->
        when (entry) {
            is DoneEntry.Single -> item(key = entry.key) {
                DoneTaskRow(entry.row, showColony = false, onOpenTask, onReopen)
            }
            is DoneEntry.Tasks -> {
                item(key = entry.key) {
                    val dates = rememberDateFormatter()
                    ListItem(
                        headlineContent = { Text(entry.title) },
                        supportingContent = {
                            val colonies = pluralStringResource(R.plurals.reminders_task_group_colonies, entry.rows.size, entry.rows.size)
                            Text(listOfNotNull(entry.apiaryName, colonies, dates.format(entry.doneOn)).joinToString(" · "))
                        },
                        modifier = Modifier.clickable { onToggle(entry.key) },
                    )
                    HorizontalDivider()
                }
                if (entry.expanded) {
                    item(key = entry.key + "/all") {
                        TextButton(onClick = { onReopen(entry.rows.map { it.id }) }, modifier = Modifier.padding(start = 24.dp)) {
                            Text(stringResource(R.string.reminders_mark_all_open))
                        }
                    }
                    items(entry.rows, key = { "done/${it.id}" }) { row -> DoneTaskRow(row, showColony = true, onOpenTask, onReopen, indent = true) }
                }
            }
        }
    }
}

@Composable
private fun DoneTaskRow(row: DoneRow, showColony: Boolean, onOpenTask: (UUID) -> Unit, onReopen: (List<UUID>) -> Unit, indent: Boolean = false) {
    val reopen = stringResource(R.string.reminders_mark_open)
    val dates = rememberDateFormatter()
    ListItem(
        leadingContent = {
            Checkbox(
                checked = true,
                onCheckedChange = { onReopen(listOf(row.id)) },
                modifier = Modifier.semantics { contentDescription = reopen },
            )
        },
        headlineContent = { Text(if (showColony) colonyLabel(row.colonyName) else row.title) },
        // HV-30: a task of a container names it.
        supportingContent = { Text(listOfNotNull(row.container?.let { containerText(it) }, dates.format(row.dueDate)).joinToString(" · ")) },
        modifier = Modifier.padding(start = if (indent) 24.dp else 0.dp).clickable { onOpenTask(row.id) },
    )
    HorizontalDivider()
}

/** HV-30: the name of a task's container, or "Deleted container". */
@Composable
internal fun containerText(label: ContainerLabel): String = label.name ?: stringResource(R.string.reminders_task_container_deleted)
