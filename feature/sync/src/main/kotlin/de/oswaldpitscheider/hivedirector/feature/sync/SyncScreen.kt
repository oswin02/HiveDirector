package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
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
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import java.util.UUID
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.text.format.Formatter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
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
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Sync: folder, last sync, state, sync now, choose or disconnect the folder, notices (SY-01–SY-20). */
@Composable
internal fun SyncScreen(onClose: () -> Unit, viewModel: SyncViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val canRebuild by viewModel.canRebuild.collectAsStateWithLifecycle()
    val disconnectNotice by viewModel.disconnectNotice.collectAsStateWithLifecycle()
    var confirmingDisconnect by rememberSaveable { mutableStateOf(false) }
    var confirmingRebuild by rememberSaveable { mutableStateOf(false) }
    var confirmingCopies by rememberSaveable { mutableStateOf(false) }
    // SY-02, SY-03: the system dialog offers every folder provider: Drive, Nextcloud, OneDrive, local storage.
    val chooseFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.choose(it.toString()) }
    }
    // BU-04, BU-05: first the person, then the folder from the system dialog.
    var choosingPerson by rememberSaveable { mutableStateOf(false) }
    var personForFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var disconnectingPerson by rememberSaveable { mutableStateOf<String?>(null) }
    // BU-10, BU-14: the business folder from the system dialog; disconnecting asks first.
    var disconnectingBusiness by rememberSaveable { mutableStateOf(false) }
    val chooseBusinessFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.connectBusinessFolder(uri.toString())
    }
    val choosePersonFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val person = personForFolder
        if (uri != null && person != null) viewModel.connectPersonFolder(UUID.fromString(person), uri.toString())
        personForFolder = null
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
            // SY-29: the database may be too large for Android's backup.
            if (state.backupNotice) {
                Notice(stringResource(if (state.folderUri == null) R.string.sync_backup_notice_off else R.string.sync_backup_notice))
            }
            if (state.folderUri == null) {
                Text(stringResource(R.string.sync_off_explanation), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { chooseFolder.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.sync_choose_folder))
                }
            } else {
                Connected(
                    state = state,
                    onLoadPeriod = viewModel::setAttachmentLoadPeriod,
                    onSyncNow = viewModel::syncNow,
                    onChooseFolder = { chooseFolder.launch(null) },
                    onDeleteCopies = { confirmingCopies = true },
                    onDisconnect = { confirmingDisconnect = true },
                )
                // SY-34: a damaged beekeeping file can be replaced with this phone's records, after a confirmation.
                if (canRebuild) {
                    OutlinedButton(onClick = { confirmingRebuild = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.sync_rebuild))
                    }
                }
            }
            HorizontalDivider()
            PersonFolders(
                state = state,
                onConnect = { choosingPerson = true },
                onDisconnect = { disconnectingPerson = it },
            )
            // BU-18, BU-19: what a disconnection left on this phone.
            disconnectNotice?.let { Notice(disconnectText(it)) }
            HorizontalDivider()
            BusinessFolder(
                state = state,
                onConnect = { chooseBusinessFolder.launch(null) },
                onDisconnect = { disconnectingBusiness = true },
            )
            if (state.notices.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(R.string.sync_notices), style = MaterialTheme.typography.titleMedium)
                state.notices.forEach { Notice(noticeText(it)) }
            }
        }
    }

    if (choosingPerson) {
        AlertDialog(
            onDismissRequest = { choosingPerson = false },
            title = { Text(stringResource(R.string.sync_person_choose)) },
            text = {
                Column {
                    state.connectablePersons.forEach { person ->
                        TextButton(
                            onClick = {
                                choosingPerson = false
                                personForFolder = person.meta.id.toString()
                                choosePersonFolder.launch(null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(person.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosingPerson = false }) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }

    if (disconnectingBusiness) {
        AlertDialog(
            onDismissRequest = { disconnectingBusiness = false },
            title = { Text(stringResource(R.string.sync_business_disconnect_title)) },
            text = { Text(stringResource(R.string.sync_business_disconnect_text)) },
            confirmButton = {
                TextButton(onClick = {
                    disconnectingBusiness = false
                    viewModel.disconnectBusinessFolder()
                }) { Text(stringResource(R.string.sync_disconnect)) }
            },
            dismissButton = { TextButton(onClick = { disconnectingBusiness = false }) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
    disconnectingPerson?.let { person ->
        var removeOthers by rememberSaveable { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { disconnectingPerson = null },
            title = { Text(stringResource(R.string.sync_person_disconnect_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.sync_person_disconnect_text))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = removeOthers, onCheckedChange = { removeOthers = it })
                        Text(stringResource(R.string.sync_person_remove_others))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    disconnectingPerson = null
                    viewModel.disconnectPersonFolder(UUID.fromString(person), removeOthers)
                }) { Text(stringResource(R.string.sync_disconnect)) }
            },
            dismissButton = { TextButton(onClick = { disconnectingPerson = null }) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }

    // SY-27: the count in the question is the one the screen shows.
    if (confirmingCopies && state.mergedCopies > 0) {
        ConfirmDialog(
            title = stringResource(R.string.sync_delete_copies_title),
            text = pluralStringResource(R.plurals.sync_delete_copies_text, state.mergedCopies, state.mergedCopies),
            confirmLabel = stringResource(UiR.string.core_ui_delete),
            onConfirm = {
                confirmingCopies = false
                viewModel.deleteMergedCopies()
            },
            onDismiss = { confirmingCopies = false },
        )
    }

    if (confirmingRebuild) {
        ConfirmDialog(
            title = stringResource(R.string.sync_rebuild_title),
            text = stringResource(R.string.sync_rebuild_text),
            confirmLabel = stringResource(R.string.sync_rebuild),
            onConfirm = {
                confirmingRebuild = false
                viewModel.rebuildSyncFile()
            },
            onDismiss = { confirmingRebuild = false },
        )
    }

    if (confirmingDisconnect) {
        ConfirmDialog(
            title = stringResource(R.string.sync_disconnect_title),
            text = stringResource(R.string.sync_disconnect_text),
            confirmLabel = stringResource(R.string.sync_disconnect),
            onConfirm = {
                confirmingDisconnect = false
                viewModel.disconnect()
            },
            onDismiss = { confirmingDisconnect = false },
        )
    }
}

/** BU-10, BU-12, BU-14: the business folder of the management, with the line about who sees it. */
@Composable
private fun BusinessFolder(state: SyncScreenState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    Text(stringResource(R.string.sync_business_folder), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.sync_business_explanation), style = MaterialTheme.typography.bodyMedium)
    val business = state.businessFolder
    if (business == null) {
        OutlinedButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sync_business_connect)) }
    } else {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FactItem(label = stringResource(R.string.sync_folder), value = business.folderName ?: stringResource(R.string.sync_folder_unreachable))
                FactItem(label = stringResource(R.string.sync_state), value = stringResource(statusLabel(business.status)))
                (business.status as? SyncStatus.Failed)?.let { Notice(stringResource(errorText(it.error))) }
                TextButton(onClick = onDisconnect) { Text(stringResource(R.string.sync_disconnect)) }
            }
        }
    }
}

/** BU-04 to BU-06, BU-08: the connected person folders and the way to connect another. */
@Composable
private fun PersonFolders(state: SyncScreenState, onConnect: () -> Unit, onDisconnect: (String) -> Unit) {
    Text(stringResource(R.string.sync_person_folders), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.sync_person_explanation), style = MaterialTheme.typography.bodyMedium)
    state.personFolders.forEach { entry ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.personName ?: stringResource(R.string.sync_person_unknown), style = MaterialTheme.typography.titleSmall)
                FactItem(label = stringResource(R.string.sync_folder), value = entry.folderName ?: stringResource(R.string.sync_folder_unreachable))
                FactItem(label = stringResource(R.string.sync_state), value = stringResource(statusLabel(entry.status)))
                (entry.status as? SyncStatus.Failed)?.let { Notice(stringResource(errorText(it.error))) }
                TextButton(onClick = { onDisconnect(entry.person.toString()) }) { Text(stringResource(R.string.sync_disconnect)) }
            }
        }
    }
    // BU-05: without This is me only the choice of a person is offered, with a hint.
    if (state.thisIsMeMissing) Text(stringResource(R.string.sync_person_this_is_me), style = MaterialTheme.typography.bodySmall)
    OutlinedButton(onClick = onConnect, enabled = state.connectablePersons.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_person_connect))
    }
    if (state.connectablePersons.isEmpty() && state.personFolders.isEmpty()) {
        Text(stringResource(R.string.sync_person_add_people), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Connected(state: SyncScreenState, onLoadPeriod: (AttachmentLoadPeriod) -> Unit, onSyncNow: () -> Unit, onChooseFolder: () -> Unit, onDeleteCopies: () -> Unit, onDisconnect: () -> Unit) {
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
    // AT-10
    if (state.attachments.count > 0) FactItem(label = stringResource(R.string.sync_attachments), value = attachmentsText(state.attachments))
    // AT-13
    DropdownField(
        label = stringResource(R.string.sync_load_period),
        options = AttachmentLoadPeriod.entries.map { it to stringResource(loadPeriodLabel(it)) },
        selected = state.attachmentLoadPeriod,
        onSelect = onLoadPeriod,
    )
    Button(onClick = onSyncNow, enabled = !running, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_now))
    }
    OutlinedButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_choose_other_folder))
    }
    // SY-27
    if (state.mergedCopies > 0) {
        OutlinedButton(onClick = onDeleteCopies, modifier = Modifier.fillMaxWidth()) {
            Text(pluralStringResource(R.plurals.sync_delete_copies, state.mergedCopies, state.mergedCopies))
        }
    }
    TextButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sync_disconnect))
    }
}

private fun loadPeriodLabel(period: AttachmentLoadPeriod) = when (period) {
    AttachmentLoadPeriod.THIS_AND_LAST_SEASON -> R.string.sync_load_period_season
    AttachmentLoadPeriod.LAST_3_YEARS -> R.string.sync_load_period_3_years
    AttachmentLoadPeriod.ALL -> R.string.sync_load_period_all
}

/** AT-10, e.g. "12 files · 4.6 MB · 3 still to load". */
@Composable
private fun attachmentsText(status: AttachmentStatus): String {
    val context = LocalContext.current
    val parts = buildList {
        add(pluralStringResource(R.plurals.sync_attachments_count, status.count, status.count))
        add(Formatter.formatShortFileSize(context, status.bytes))
        if (status.onRequest > 0) add(pluralStringResource(R.plurals.sync_attachments_on_request, status.onRequest, status.onRequest))
        if (status.toLoad > 0) add(pluralStringResource(R.plurals.sync_attachments_to_load, status.toLoad, status.toLoad))
        if (status.damaged > 0) add(pluralStringResource(R.plurals.sync_attachments_damaged, status.damaged, status.damaged))
    }
    return parts.joinToString(" · ")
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

/** BU-18, BU-19. */
@Composable
private fun disconnectText(notice: DisconnectNotice): String = when (notice) {
    DisconnectNotice.BusinessNotSynced -> stringResource(R.string.sync_business_not_synced)
    is DisconnectNotice.PersonRecordsKept -> pluralStringResource(R.plurals.sync_person_records_kept, notice.count, notice.count)
}

/** SY-06, SY-07, SY-08, SY-32. */
private fun errorText(error: SyncError): Int = when (error) {
    SyncError.CONNECTION_LOST -> R.string.sync_error_connection_lost
    SyncError.FILE_DAMAGED -> R.string.sync_error_damaged
    SyncError.UPDATE_NEEDED -> R.string.sync_error_update
    SyncError.INTERRUPTED -> R.string.sync_error_interrupted
}
