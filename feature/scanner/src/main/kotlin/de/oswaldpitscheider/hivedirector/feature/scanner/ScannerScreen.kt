package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.ui.component.hiveTypeText
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.RadioRow
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import java.util.UUID

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ScannerEntryPoint {
    fun camera(): BarcodeCamera
}

/** The in-app scanner (QR-20, QR-21) and what a scan leads to (QR-22–QR-25). */
@Composable
internal fun ScannerScreen(
    onNavigate: (ScanNavigation) -> Unit,
    onClose: () -> Unit,
    viewModel: ScanViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val camera = remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).camera() }
    LaunchedEffect(state.navigation) {
        state.navigation?.let {
            viewModel.navigated()
            onNavigate(it)
        }
    }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.scanner_title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            CameraPermissionGate {
                camera.Preview(onCode = viewModel::onCode, modifier = Modifier.fillMaxSize())
                Text(
                    stringResource(R.string.scanner_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
                )
            }
        }
    }

    // Scanning goes on once a notice is closed.
    ScanDialogs(state, viewModel, onDismiss = viewModel::dismiss)
}

/** What a scan leads to besides a screen: a notice (QR-24) or the offer of a new hive (QR-25). */
@Composable
internal fun ScanDialogs(state: ScanState, viewModel: ScanViewModel, onDismiss: () -> Unit) {
    state.notice?.let { notice ->
        NoticeDialog(noticeText(notice), onDismiss = onDismiss)
    }
    state.newContainer?.let { form -> NewContainerDialog(form, viewModel::updateNewContainer, viewModel::createContainer, viewModel::dismiss) }
    state.newHive?.let { form ->
        NewHiveDialog(form, state.apiaries, state.typeChoices, state.freeColonies, viewModel::updateNewHive, viewModel::createHive, onDismiss)
    }
}

@Composable
internal fun noticeText(notice: ScanNotice): String = when (notice) {
    ScanNotice.NotHiveDirectorCode -> stringResource(R.string.scanner_notice_foreign)
    ScanNotice.DeletedHive -> stringResource(R.string.scanner_notice_deleted)
    is ScanNotice.NumberTaken -> stringResource(R.string.scanner_notice_taken, notice.number, notice.owner)
    is ScanNotice.Rejected -> stringResource(R.string.scanner_notice_rejected)
    ScanNotice.NotAtApiary -> stringResource(R.string.scanner_notice_not_at_apiary)
    ScanNotice.AlreadyAtApiary -> stringResource(R.string.scanner_notice_already_at_apiary)
    ScanNotice.HiveOccupied -> stringResource(R.string.scanner_notice_occupied)
    ScanNotice.HiveRetired -> stringResource(R.string.scanner_notice_retired)
    ScanNotice.DeletedContainer -> stringResource(R.string.scanner_notice_deleted_container)
    ScanNotice.ContainerInUse -> stringResource(R.string.scanner_notice_container_in_use)
    ScanNotice.UnknownLabel -> stringResource(R.string.scanner_notice_unknown_label)
    ScanNotice.HiveWithoutColony -> stringResource(R.string.scanner_notice_no_colony)
    is ScanNotice.RemovalNotAllowed -> stringResource(R.string.scanner_notice_removal_not_allowed, colonyLabel(notice.colony))
    is ScanNotice.AlreadyRecorded -> stringResource(R.string.scanner_notice_recorded, colonyLabel(notice.colony))
}

/**
 * QR-25: a label printed in advance; the number and the UUID come from the label. With [freeColonies] it also asks
 * what lives in the hive, offering an existing colony only when there is one; without, it does not ask (HM-40).
 */
@Composable
internal fun NewHiveDialog(
    form: NewHiveForm,
    apiaries: List<Pair<UUID?, String>>,
    typeChoices: List<HiveTypeChoice>,
    freeColonies: List<Pair<UUID, String?>>?,
    onChange: (NewHiveForm) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val none = stringResource(R.string.scanner_new_hive_no_apiary)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scanner_new_hive_title, form.number)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.scanner_new_hive_text))
                FormTextField(stringResource(R.string.scanner_new_hive_name), form.name, { onChange(form.copy(name = it)) }, maxLength = Hive.NAME_ENTERED_MAX_LENGTH)
                PickerField(
                    label = stringResource(R.string.scanner_new_hive_apiary),
                    options = apiaries.map { (id, name) -> id to (if (id == null) none else name) },
                    selected = form.apiaryId,
                    onSelect = { onChange(form.copy(apiaryId = it)) },
                )
                // QR-39: preselected from the label.
                PickerField(
                    label = stringResource(UiR.string.core_ui_hive_type),
                    options = typeChoices.map { it to hiveTypeText(it) },
                    selected = form.type,
                    onSelect = { onChange(form.copy(type = it)) },
                )
                if (freeColonies != null) OccupantChoices(form, freeColonies, onChange)
            }
        },
        confirmButton = {
            TextButton(onClick = onCreate, enabled = form.canCreate) { Text(stringResource(R.string.scanner_new_hive_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

/** QR-25: a new colony, an existing colony without a hive, or nothing. */
@Composable
private fun OccupantChoices(form: NewHiveForm, freeColonies: List<Pair<UUID, String?>>, onChange: (NewHiveForm) -> Unit) {
    @Composable
    fun choice(label: Int, choice: OccupantChoice) =
        RadioRow(stringResource(label), selected = form.occupant == choice, onClick = { onChange(form.copy(occupant = choice)) })

    Text(stringResource(R.string.scanner_new_hive_occupant), style = MaterialTheme.typography.titleSmall)
    Column(Modifier.selectableGroup()) {
        choice(R.string.scanner_new_hive_new_colony, OccupantChoice.NEW_COLONY)
        if (freeColonies.isNotEmpty()) choice(R.string.scanner_new_hive_existing_colony, OccupantChoice.EXISTING)
        choice(R.string.scanner_new_hive_nothing, OccupantChoice.NOTHING)
    }
    if (form.occupant == OccupantChoice.EXISTING) {
        val unnamed = colonyLabel(null)
        PickerField(
            label = stringResource(R.string.scanner_new_hive_colony),
            options = freeColonies.map { (id, name) -> Pair<UUID?, String>(id, name ?: unnamed) },
            selected = form.colonyId,
            onSelect = { onChange(form.copy(colonyId = it)) },
        )
    }
}

/** QR-47: a label no container was created for offers its container; the name from the label can be changed. */
@Composable
internal fun NewContainerDialog(form: NewContainerForm, onChange: (NewContainerForm) -> Unit, onCreate: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scanner_new_container_title)) },
        text = {
            Column {
                Text(stringResource(R.string.scanner_new_container_text))
                FormTextField(
                    label = stringResource(R.string.scanner_new_container_name),
                    value = form.name,
                    onValueChange = { onChange(form.copy(name = it, error = null)) },
                    error = form.error?.let { stringResource(if (it == ValidationError.CONTAINER_NAME_TAKEN) R.string.scanner_new_container_taken else R.string.scanner_new_container_invalid) },
                    maxLength = 20,
                )
            }
        },
        confirmButton = { TextButton(onClick = onCreate) { Text(stringResource(R.string.scanner_new_container_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
