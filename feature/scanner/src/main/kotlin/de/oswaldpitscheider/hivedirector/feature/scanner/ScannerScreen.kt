package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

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
        AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(noticeText(notice)) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_ok)) } },
        )
    }
    state.newHive?.let { form -> NewHiveDialog(form, state.apiaries, viewModel, onDismiss) }
}

@Composable
internal fun noticeText(notice: ScanNotice): String = when (notice) {
    ScanNotice.NotHiveDirectorCode -> stringResource(R.string.scanner_notice_foreign)
    ScanNotice.DeletedHive -> stringResource(R.string.scanner_notice_deleted)
    is ScanNotice.NumberTaken -> stringResource(R.string.scanner_notice_taken, notice.number, notice.owner)
    is ScanNotice.Rejected -> stringResource(R.string.scanner_notice_rejected)
    ScanNotice.NotInRound -> stringResource(R.string.scanner_notice_not_in_round)
    ScanNotice.NotAtApiary -> stringResource(R.string.scanner_notice_not_at_apiary)
}

/** QR-25: a label printed in advance; the number and the UUID come from the label. */
@Composable
private fun NewHiveDialog(form: NewHiveForm, apiaries: List<Pair<UUID?, String>>, viewModel: ScanViewModel, onDismiss: () -> Unit) {
    val none = stringResource(R.string.scanner_new_hive_no_apiary)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scanner_new_hive_title, form.number)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.scanner_new_hive_text))
                FormTextField(stringResource(R.string.scanner_new_hive_name), form.name, { viewModel.updateNewHive(form.copy(name = it)) })
                PickerField(
                    label = stringResource(R.string.scanner_new_hive_apiary),
                    options = apiaries.map { (id, name) -> id to (if (id == null) none else name) },
                    selected = form.apiaryId,
                    onSelect = { viewModel.updateNewHive(form.copy(apiaryId = it)) },
                )
            }
        },
        confirmButton = { TextButton(onClick = viewModel::createHive) { Text(stringResource(R.string.scanner_new_hive_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
