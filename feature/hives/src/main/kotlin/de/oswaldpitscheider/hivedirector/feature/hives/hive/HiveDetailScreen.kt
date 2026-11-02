package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.qr.QrImage
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import de.oswaldpitscheider.hivedirector.feature.hives.placementPeriod
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun HiveDetailScreen(
    id: UUID,
    fromScan: Boolean,
    printedNumber: String?,
    onOpenColony: (UUID) -> Unit,
    onEdit: () -> Unit,
    onMigrate: () -> Unit,
    onClose: () -> Unit,
    viewModel: HiveDetailViewModel = hiltViewModel<HiveDetailViewModel, HiveDetailViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = (state.content as? ScreenState.Content)?.value?.displayName.orEmpty()
    ReadableScaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        StateContent(state.content, Modifier.padding(padding)) { hive ->
            HiveDetailContent(hive, fromScan, printedNumber, onOpenColony = onOpenColony, onEdit = onEdit, onMigrate = onMigrate, onDelete = viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(R.string.hives_hive_delete_title)) },
            text = { Text(stringResource(R.string.hives_hive_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDialog) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
    if (state.deleteBlocked) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(R.string.hives_hive_delete_blocked_title)) },
            text = { Text(stringResource(R.string.hives_hive_delete_blocked_text)) },
            confirmButton = { TextButton(onClick = viewModel::dismissDialog) { Text(stringResource(UiR.string.core_ui_ok)) } },
        )
    }
}

@Composable
private fun HiveDetailContent(
    hive: HiveDetail,
    fromScan: Boolean,
    printedNumber: String?,
    onOpenColony: (UUID) -> Unit,
    onEdit: () -> Unit,
    onMigrate: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // IN-09: a scanned hive without a colony says so; QR-23: a label with an old number.
        if (fromScan && hive.currentColony == null) ScanHint(stringResource(R.string.hives_scan_no_colony))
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
        FactItem(stringResource(R.string.hives_hive_apiary), hive.apiaryName ?: stringResource(R.string.hives_hive_no_apiary))
        FactItem(
            stringResource(R.string.hives_hive_status),
            stringResource(if (hive.retired) R.string.hives_status_retired else R.string.hives_status_active),
        )
        FactItem(
            label = stringResource(R.string.hives_hive_colony),
            value = hive.currentColony ?: stringResource(R.string.hives_hive_is_empty),
            onClick = hive.currentColonyId?.let { id -> { onOpenColony(id) } },
        )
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
                headlineContent = { Text(row.colonyName ?: stringResource(R.string.hives_deleted_colony)) },
                supportingContent = { Text(period) },
            )
            HorizontalDivider()
        }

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
