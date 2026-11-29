package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog

/** HM-40: picks a hive for a colony by scanning its label; returns to the picker once a hive is chosen. */
@Composable
internal fun ScanPickScreen(onClose: () -> Unit, viewModel: ScanPickViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    ScanFrame(R.string.scanner_title, onClose) {
        ScanView(viewModel::onCode) {
            ScanHint(stringResource(R.string.scanner_pick_hint))
        }
    }
    state.notice?.let { notice -> NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss) }
    state.newHive?.let { form ->
        NewHiveDialog(form, state.apiaries, state.typeChoices, freeColonies = null, viewModel::updateNewHive, viewModel::createHive, viewModel::dismiss)
    }
}
