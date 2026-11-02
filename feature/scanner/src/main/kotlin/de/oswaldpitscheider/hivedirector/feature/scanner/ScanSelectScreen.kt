package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** WA-08: selects the colonies of an apiary by scanning hive after hive; "Done" returns to the colony list. */
@Composable
internal fun ScanSelectScreen(
    apiaryId: UUID,
    onClose: () -> Unit,
    viewModel: ScanSelectViewModel = hiltViewModel<ScanSelectViewModel, ScanSelectViewModel.Factory>(
        key = "select/$apiaryId",
        creationCallback = { it.create(apiaryId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val camera = remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).camera() }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.confirmations) { if (state.confirmations > 0) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.scanner_select_title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            CameraPermissionGate {
                camera.Preview(onCode = viewModel::onCode, modifier = Modifier.fillMaxSize())
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.scanner_select_hint), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        pluralStringResource(R.plurals.scanner_select_count, state.selected, state.selected),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scanner_select_done)) }
                }
            }
        }
    }
    state.notice?.let { notice ->
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            text = { Text(noticeText(notice)) },
            confirmButton = { TextButton(onClick = viewModel::dismiss) { Text(stringResource(UiR.string.core_ui_ok)) } },
        )
    }
}
