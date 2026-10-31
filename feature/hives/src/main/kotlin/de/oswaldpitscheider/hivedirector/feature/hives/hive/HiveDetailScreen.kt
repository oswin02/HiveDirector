package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.qr.QrImage
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.StateContent
import de.oswaldpitscheider.hivedirector.feature.hives.R
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun HiveDetailScreen(
    id: UUID,
    onOpenColony: (UUID) -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    viewModel: HiveDetailViewModel = hiltViewModel<HiveDetailViewModel, HiveDetailViewModel.Factory>(
        key = id.toString(),
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = (state.content as? ScreenState.Content)?.value?.displayName.orEmpty()
    Scaffold(topBar = { AppTopBar(title, onBack = onClose) }) { padding ->
        StateContent(state.content, Modifier.padding(padding)) { hive ->
            HiveDetailContent(hive, onOpenColony = onOpenColony, onEdit = onEdit, onDelete = viewModel::requestDelete)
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
private fun HiveDetailContent(hive: HiveDetail, onOpenColony: (UUID) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val dates = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QrImage(
            content = hive.qrContent,
            contentDescription = stringResource(R.string.hives_qr_description, hive.number),
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.CenterHorizontally),
        )
        Fact(stringResource(R.string.hives_hive_number), hive.number)
        Fact(stringResource(R.string.hives_hive_apiary), hive.apiaryName ?: stringResource(R.string.hives_hive_no_apiary))
        Fact(
            stringResource(R.string.hives_hive_status),
            stringResource(if (hive.retired) R.string.hives_status_retired else R.string.hives_status_active),
        )
        Fact(
            label = stringResource(R.string.hives_hive_colony),
            value = hive.currentColony ?: stringResource(R.string.hives_hive_is_empty),
            onClick = hive.currentColonyId?.let { id -> { onOpenColony(id) } },
        )
        hive.notes?.let { Fact(stringResource(R.string.hives_hive_notes), it) }

        Text(
            stringResource(R.string.hives_hive_history),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (hive.history.isEmpty()) {
            Text(stringResource(R.string.hives_hive_history_none))
        }
        hive.history.forEach { row ->
            val period = if (row.to == null) {
                stringResource(R.string.hives_since, dates.format(row.from))
            } else {
                stringResource(R.string.hives_period, dates.format(row.from), dates.format(row.to))
            }
            ListItem(
                headlineContent = { Text(row.colonyName ?: stringResource(R.string.hives_deleted_colony)) },
                supportingContent = { Text(period) },
            )
            HorizontalDivider()
        }

        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text(stringResource(UiR.string.core_ui_edit))
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(UiR.string.core_ui_delete))
        }
    }
}

@Composable
private fun Fact(label: String, value: String, onClick: (() -> Unit)? = null) {
    ListItem(
        overlineContent = { Text(label) },
        headlineContent = { Text(value) },
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}
