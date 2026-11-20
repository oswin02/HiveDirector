package de.oswaldpitscheider.hivedirector.feature.scanner

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator

/**
 * QR-26: a label's link opened outside the app, handled like a scan without the camera. It makes way for the
 * colony or hive; a notice or a declined new hive closes it.
 */
@Composable
internal fun ScanLinkScreen(
    link: String,
    onNavigate: (ScanNavigation) -> Unit,
    onClose: () -> Unit,
    viewModel: ScanViewModel = hiltViewModel<ScanViewModel, ScanViewModel.Factory>(
        key = "link/$link",
        creationCallback = { it.create(null) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Once per link, also after a rotation.
    var handled by rememberSaveable(link) { mutableStateOf(false) }
    LaunchedEffect(link) {
        if (!handled) {
            handled = true
            viewModel.onCode(link)
        }
    }
    LaunchedEffect(state.navigation) {
        state.navigation?.let {
            viewModel.navigated()
            onNavigate(it)
        }
    }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.scanner_title), onBack = onClose) }) { padding ->
        LoadingIndicator(Modifier.padding(padding))
    }
    ScanDialogs(state, viewModel) {
        viewModel.dismiss()
        onClose()
    }
}
