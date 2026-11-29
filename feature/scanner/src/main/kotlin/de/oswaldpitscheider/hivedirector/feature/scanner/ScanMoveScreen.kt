package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog
import java.util.UUID

/** WA-20, ADR 0080: each scan moves a hive here or sets up a new one with its colony; "Done" shows a summary. */
@Composable
internal fun ScanMoveScreen(
    apiaryId: UUID,
    onClose: () -> Unit,
    viewModel: ScanMoveViewModel = hiltViewModel<ScanMoveViewModel, ScanMoveViewModel.Factory>(
        key = "move/$apiaryId",
        creationCallback = { it.create(apiaryId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.confirmations) { if (state.confirmations > 0) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    ScanFrame(R.string.scanner_move_title, onClose) {
        ScanView(viewModel::onCode) {
            ScanPanel {
                Text(stringResource(R.string.scanner_move_hint), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Text(
                    pluralStringResource(R.plurals.scanner_move_moved, state.moved, state.moved),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    pluralStringResource(R.plurals.scanner_move_created, state.created, state.created),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Button(
                    onClick = viewModel::done,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.scanner_move_done)) }
            }
        }
    }
    state.notice?.let { notice ->
        NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss)
    }
    state.summary?.let { summary ->
        NoticeDialog(onDismiss = onClose, title = stringResource(R.string.scanner_move_summary_title)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pluralStringResource(R.plurals.scanner_move_moved, summary.moved, summary.moved))
                Text(pluralStringResource(R.plurals.scanner_move_created, summary.created, summary.created))
            }
        }
    }
}
