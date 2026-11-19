package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.migrate.MigrateSource
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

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
    onQueens: () -> Unit,
    onFormation: () -> Unit,
    onFormed: () -> Unit,
    onSelectAll: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(UiR.string.core_ui_more_actions))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        @Composable
        fun item(text: Int, action: () -> Unit) =
            DropdownMenuItem(text = { Text(stringResource(text)) }, onClick = { open = false; action() })
        if (apiaryId != null) {
            onEditApiary?.let { item(R.string.hives_apiary_edit, it) }
            item(R.string.hives_apiary_add_task) { selecting.addTask(apiaryId) }
            item(R.string.hives_migrate) { onMigrate(MigrateSource.Apiary(apiaryId)) }
            item(R.string.hives_selection_all, onSelectAll)
            item(R.string.hives_selection_scan) { selecting.scan(apiaryId) }
            item(R.string.hives_move_by_scan) { selecting.moveByScan(apiaryId) }
            item(R.string.hives_scan_with_template, selecting.scanWithTemplate)
            item(R.string.hives_scan_removals, selecting.scanRemovals)
        } else {
            item(R.string.hives_selection_all_shown, onSelectAll)
            item(R.string.hives_scan_removals, selecting.scanRemovals)
        }
        // QN-01: the queens of the operation, wherever their colonies stand.
        item(R.string.hives_queens, onQueens)
        // CF-02: forming a colony without a mother colony chosen yet.
        item(R.string.hives_formation, onFormation)
        // CF-12: the formed colonies, until the area Breeding lists them.
        item(R.string.hives_formed, onFormed)
    }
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
