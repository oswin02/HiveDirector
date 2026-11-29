package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.component.MenuEntry
import de.oswaldpitscheider.hivedirector.core.ui.component.MoreMenu
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateSource
import java.util.UUID

/** What a colony list does with selected colonies (WA-08 to WA-10, WA-19) and at an apiary; the screens belong to other features. */
class SelectingActions(
    val scan: (apiaryId: UUID) -> Unit,
    val treat: (colonyIds: List<UUID>) -> Unit,
    val task: (colonyIds: List<UUID>) -> Unit,
    /** TP-20: one record of a template for each of the colonies. */
    val template: (colonyIds: List<UUID>) -> Unit,
    /** TP-21: scans hive after hive and gives each colony a record of a template. */
    val scanWithTemplate: () -> Unit,
    /** HV-14: scans hive after hive and records the honey removal of each colony. */
    val scanRemovals: () -> Unit,
    /** WA-20: scans the hives of other apiaries to move them to this one. */
    val moveByScan: (apiaryId: UUID) -> Unit,
    /** WA-22: adds a task with the apiary chosen. */
    val addTask: (apiaryId: UUID) -> Unit,
)

/**
 * LF-17, LF-19: the menu of the top bar. In the list of all colonies ([apiaryId] null) it only selects all; at an apiary
 * it also edits the apiary, adds a task to it (WA-22), migrates it, selects, moves hives here by scan (WA-20) and scans with a template.
 */
@Composable
internal fun ColonyListMenu(
    apiaryId: UUID?,
    selecting: SelectingActions,
    onEditApiary: (() -> Unit)?,
    onMigrate: (MigrateSource) -> Unit,
    onSelectAll: () -> Unit,
) {
    @Composable
    fun item(text: Int, action: () -> Unit) = MenuEntry(stringResource(text), onClick = action)
    MoreMenu(
        if (apiaryId != null) {
            listOfNotNull(
                onEditApiary?.let { item(R.string.hives_apiary_edit, it) },
                item(R.string.hives_apiary_add_task) { selecting.addTask(apiaryId) },
                item(R.string.hives_migrate) { onMigrate(MigrateSource.Apiary(apiaryId)) },
                item(R.string.hives_selection_all, onSelectAll),
                item(R.string.hives_selection_scan) { selecting.scan(apiaryId) },
                item(R.string.hives_move_by_scan) { selecting.moveByScan(apiaryId) },
                item(R.string.hives_scan_with_template, selecting.scanWithTemplate),
                item(R.string.hives_scan_removals, selecting.scanRemovals),
            )
        } else {
            listOf(
                item(R.string.hives_selection_all_shown, onSelectAll),
                item(R.string.hives_scan_removals, selecting.scanRemovals),
            )
        },
    )
}

/** WA-06: what is done today at this apiary. */
@Composable
internal fun TodayProgressText(progress: TodayProgress) {
    Text(
        pluralStringResource(R.plurals.hives_today_progress, progress.inspected, progress.inspected, progress.of),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** WA-09, WA-10, TP-20, WA-12: with colonies selected, treat them, give them a task, apply a template or migrate their hives. */
@Composable
internal fun SelectionBar(
    onTreat: () -> Unit,
    onTask: () -> Unit,
    onTemplate: () -> Unit,
    onMigrate: () -> Unit,
) {
    val spacing = Arrangement.spacedBy(8.dp)
    Row(horizontalArrangement = spacing, modifier = Modifier.fillMaxWidth()) {
        Button(onClick = onTreat, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_treat)) }
        Button(onClick = onTask, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_task)) }
    }
    Row(horizontalArrangement = spacing, modifier = Modifier.fillMaxWidth()) {
        Button(onClick = onTemplate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_selection_template)) }
        Button(onClick = onMigrate, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.hives_migrate)) }
    }
}
