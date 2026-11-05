package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import dagger.hilt.android.EntryPointAccessors
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.NoticeDialog

/** HM-40: picks a hive for a colony by scanning its label; returns to the picker once a hive is chosen. */
@Composable
internal fun ScanPickScreen(onClose: () -> Unit, viewModel: ScanPickViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val camera = remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).camera() }
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.scanner_title), onBack = onClose) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            CameraPermissionGate {
                camera.Preview(onCode = viewModel::onCode, modifier = Modifier.fillMaxSize())
                Text(
                    stringResource(R.string.scanner_pick_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
                )
            }
        }
    }
    state.notice?.let { notice -> NoticeDialog(noticeText(notice), onDismiss = viewModel::dismiss) }
    state.newHive?.let { form ->
        NewHiveDialog(form, state.apiaries, state.typeChoices, freeColonies = null, viewModel::updateNewHive, viewModel::createHive, viewModel::dismiss)
    }
}
