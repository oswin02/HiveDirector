package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog

/** QR-45: picks a free container for a batch by scanning its label; returns to the batch form once it is chosen. */
@Composable
internal fun ScanContainerPickScreen(onClose: () -> Unit, viewModel: ScanContainerPickViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    ScanFrame(R.string.scanner_title, onClose) {
        ScanView(viewModel::onCode) {
            ScanHint(stringResource(R.string.scanner_pick_container_hint))
        }
    }
    state.notice?.let { notice -> NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss) }
    state.newContainer?.let { form -> NewContainerDialog(form, viewModel::updateNewContainer, viewModel::createContainer, viewModel::dismiss) }
}
