package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.ui.component.hiveTypeText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.ShowAllButton
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.qr.QrImage
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.placementPeriod
import java.util.UUID

@Composable
internal fun HiveDetailScreen(
    id: UUID,
    fromScan: Boolean,
    printedNumber: String?,
    onOpenColony: (UUID) -> Unit,
    onEdit: () -> Unit,
    onMigrate: () -> Unit,
    onNewColony: () -> Unit,
    onPutInExisting: () -> Unit,
    onClose: () -> Unit,
    viewModel: HiveDetailViewModel = hiltViewModel<HiveDetailViewModel, HiveDetailViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    var choosingColony by rememberSaveable { mutableStateOf(false) }

    val title = (state.content as? ScreenState.Content)?.value?.displayName.orEmpty()
    ReadableScaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        StateContent(state.content, Modifier.padding(padding)) { hive ->
            HiveDetailContent(
                hive,
                fromScan,
                printedNumber,
                onOpenColony = onOpenColony,
                // HM-39: with no colony without a hive, the only choice is a new colony.
                onPutInColony = { if (hive.hasColonyWithoutHive) choosingColony = true else onNewColony() },
                onEdit = onEdit,
                onMigrate = onMigrate,
                onDelete = viewModel::requestDelete,
                onShowAllPlacements = viewModel::showAllPlacements,
                onShowAllStays = viewModel::showAllStays,
            )
        }
    }

    if (choosingColony) {
        PutInColonyDialog(
            onNew = {
                choosingColony = false
                onNewColony()
            },
            onExisting = {
                choosingColony = false
                onPutInExisting()
            },
            onDismiss = { choosingColony = false },
        )
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.hives_hive_delete_title),
            text = stringResource(R.string.hives_hive_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDialog,
        )
    }
    if (state.deleteBlocked) {
        NoticeDialog(
            title = stringResource(R.string.hives_hive_delete_blocked_title),
            text = stringResource(R.string.hives_hive_delete_blocked_text),
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun HiveDetailContent(
    hive: HiveDetail,
    fromScan: Boolean,
    printedNumber: String?,
    onOpenColony: (UUID) -> Unit,
    onPutInColony: () -> Unit,
    onEdit: () -> Unit,
    onMigrate: () -> Unit,
    onDelete: () -> Unit,
    onShowAllPlacements: () -> Unit,
    onShowAllStays: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // IN-09: a scanned hive without a colony says so; QR-23: a label with an old number.
        if (fromScan && hive.currentColonyId == null) ScanHint(stringResource(R.string.hives_scan_no_colony))
        printedNumber?.let { ScanHint(stringResource(R.string.hives_scan_number_differs, it)) }
        // HM-13: two hives with the same number can arrive through sync; both are kept.
        if (hive.sharedNumber) ScanHint(stringResource(R.string.hives_number_shared))
        QrImage(
            content = hive.qrContent,
            contentDescription = stringResource(R.string.hives_qr_description, hive.number),
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.CenterHorizontally),
        )
        FactItem(stringResource(R.string.hives_hive_number), hive.number)
        // HT-07: a hive without a type shows none.
        hive.type?.let { FactItem(stringResource(UiR.string.core_ui_hive_type), hiveTypeText(it)) }
        FactItem(stringResource(R.string.hives_hive_apiary), hive.apiaryName ?: stringResource(R.string.hives_hive_no_apiary))
        FactItem(
            stringResource(R.string.hives_hive_status),
            stringResource(if (hive.retired) R.string.hives_status_retired else R.string.hives_status_active),
        )
        FactItem(
            label = stringResource(R.string.hives_hive_colony),
            value = if (hive.currentColonyId == null) stringResource(R.string.hives_hive_is_empty) else colonyLabel(hive.currentColony),
            onClick = hive.currentColonyId?.let { id -> { onOpenColony(id) } },
            icon = UiR.drawable.ic_emoji_nature,
        )
        if (hive.canPutInColony) {
            Button(onClick = onPutInColony, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.hives_put_in_colony)) }
        }
        hive.notes?.let { FactItem(stringResource(R.string.hives_hive_notes), it) }

        Text(
            stringResource(R.string.hives_hive_history),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (hive.history.isEmpty()) {
            Text(stringResource(R.string.hives_hive_history_none))
        }
        hive.history.forEach { row ->
            val period = placementPeriod(row.from, row.to)
            ListItem(
                headlineContent = { Text(if (row.deleted) stringResource(R.string.hives_deleted_colony) else colonyLabel(row.colonyName)) },
                supportingContent = { Text(period) },
            )
            HorizontalDivider()
        }
        // HM-43: the rest in place.
        if (hive.morePlacements) ShowAllButton(onShowAllPlacements)

        // WA-11: where the hive stood, newest first.
        Text(
            stringResource(R.string.hives_hive_stays),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (hive.stays.isEmpty()) {
            Text(stringResource(R.string.hives_hive_stays_none))
        }
        hive.stays.forEach { row ->
            val period = placementPeriod(row.from, row.to)
            ListItem(
                headlineContent = { Text(row.apiaryName ?: stringResource(R.string.hives_deleted_apiary)) },
                supportingContent = { Text(period) },
            )
            HorizontalDivider()
        }
        if (hive.moreStays) ShowAllButton(onShowAllStays)

        // WA-13: the apiary changes by migrating, not by editing.
        OutlinedButton(onClick = onMigrate, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text(stringResource(R.string.hives_migrate))
        }
        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(UiR.string.core_ui_edit))
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(UiR.string.core_ui_delete))
        }
    }
}

/** HM-39: a new colony or an existing colony without a hive. */
@Composable
private fun PutInColonyDialog(onNew: () -> Unit, onExisting: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hives_put_in_colony)) },
        text = {
            Column {
                ListItem(headlineContent = { Text(stringResource(R.string.hives_put_in_new)) }, modifier = Modifier.clickable(onClick = onNew))
                ListItem(headlineContent = { Text(stringResource(R.string.hives_put_in_existing)) }, modifier = Modifier.clickable(onClick = onExisting))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** A short notice on the hive, e.g. after a scan (IN-09, QR-23) or for a shared number (HM-13). */
@Composable
internal fun ScanHint(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
    }
}
