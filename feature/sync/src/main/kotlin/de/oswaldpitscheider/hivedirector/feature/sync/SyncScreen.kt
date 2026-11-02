package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Sync: folder, last sync, state, sync now, choose or disconnect the folder, notices (SY-01–SY-20). */
@Composable
internal fun SyncScreen(onClose: () -> Unit, viewModel: SyncViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmingDisconnect by rememberSaveable { mutableStateOf(false) }
    // SY-02, SY-03: the system dialog offers every folder provider: Drive, Nextcloud, OneDrive, local storage.
    val chooseFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.choose(it.toString()) }
    }
    LaunchedEffect(state.notices) { if (state.notices.isNotEmpty()) viewModel.noticesSeen() }

    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.sync_title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.folderUri == null) {
                Text(stringResource(R.string.sync_off_explanation), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { chooseFolder.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.sync_choose_folder))
                }
            } else {
                Connected(
                    state = state,
                    onSyncNow = viewModel::syncNow,
                    onChooseFolder = { chooseFolder.launch(null) },
                    onDisconnect = { confirmingDisconnect = true },
                )
            }
            if (state.notices.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(R.string.sync_notices), style = MaterialTheme.typography.titleMedium)
                state.notices.forEach { Notice(noticeText(it)) }
            }
        }
    }

    if (confirmingDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmingDisconnect = false },
            title = { Text(stringResource(R.string.sync_disconnect_title)) },
            text = { Text(stringResource(R.string.sync_disconnect_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDisconnect = false
                    viewModel.disconnect()
                }) { Text(stringResource(R.string.sync_disconnect)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDisconnect = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun Connected(state: SyncScreenState, onSyncNow: () -> Unit, onChooseFolder: () -> Unit, onDisconnect: () -> Unit) {
    val running = state.status == SyncStatus.Running
    FactItem(
        label = stringResource(R.string.sync_folder),
        value = state.folderName ?: stringResource(R.string.sync_folder_unreachable),
    )
    FactItem(
        label = stringResource(R.string.sync_last),
        value = state.lastSync
            ?.let { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(it.atZone(ZoneId.systemDefault())) }
            ?: stringResource(R.string.sync_last_never),
    )
    FactItem(label = stringResource(R.string.sync_state), value = stringResource(statusLabel(state.status)))
    (state.status as? SyncStatus.Failed)?.let { Notice(stringResource(errorText(it.error))) }
    Button(onClick = onSyncNow, enabled = !running, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_now))
    }
    OutlinedButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_choose_other_folder))
    }
    TextButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_disconnect))
    }
}

@Composable
private fun Notice(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
    }
}

private fun statusLabel(status: SyncStatus): Int = when (status) {
    SyncStatus.Idle -> R.string.sync_state_idle
    SyncStatus.Running -> R.string.sync_state_running
    is SyncStatus.Failed -> R.string.sync_state_error
}

/** SY-06, SY-07, SY-08. */
private fun errorText(error: SyncError): Int = when (error) {
    SyncError.CONNECTION_LOST -> R.string.sync_error_connection_lost
    SyncError.FILE_DAMAGED -> R.string.sync_error_damaged
    SyncError.UPDATE_NEEDED -> R.string.sync_error_update
}
