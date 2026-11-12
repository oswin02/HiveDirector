package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.disabled
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import java.io.File

/** PH-01: the camera in the app; takes photos one after the other until the beekeeper taps Done. [remaining] is how many still fit. */
@Composable
internal fun PhotoCaptureScreen(
    remaining: Int,
    onClose: () -> Unit,
    viewModel: PhotoCaptureViewModel = hiltViewModel<PhotoCaptureViewModel, PhotoCaptureViewModel.Factory>(
        key = "photo-capture/$remaining",
        creationCallback = { it.create(remaining) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val camera = remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).photoCamera() }
    PhotoCameraPermissionGate {
        PhotoCaptureContent(
            state = state,
            camera = camera,
            outputDir = File(context.cacheDir, "photos"),
            onShoot = viewModel::shoot,
            onSaved = viewModel::onSaved,
            onError = viewModel::onError,
            onFailureShown = viewModel::failureShown,
            onDone = onClose,
        )
    }
}

@Composable
internal fun PhotoCaptureContent(
    state: PhotoCaptureState,
    camera: PhotoCamera,
    outputDir: File,
    onShoot: () -> Unit,
    onSaved: (String) -> Unit,
    onError: (Throwable) -> Unit,
    onFailureShown: () -> Unit,
    onDone: () -> Unit,
) {
    LaunchedEffect(state.failed) { if (state.failed) onFailureShown() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        camera.Preview(takeSignal = state.shutter, outputDir = outputDir, onSaved = onSaved, onError = onError, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.failed) Text(stringResource(R.string.scanner_photo_failed), color = Color.White)
            if (!state.canShoot) Text(stringResource(R.string.scanner_photo_full), color = Color.White)
            if (state.taken > 0) {
                Text(pluralStringResource(R.plurals.scanner_photo_count, state.taken, state.taken), color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(96.dp))
                Shutter(enabled = state.canShoot, onClick = onShoot)
                Button(onClick = onDone, modifier = Modifier.size(width = 96.dp, height = 48.dp)) { Text(stringResource(R.string.scanner_photo_done)) }
            }
        }
    }
}

/** The round shutter button. */
@Composable
private fun Shutter(enabled: Boolean, onClick: () -> Unit) {
    val description = stringResource(R.string.scanner_photo_take)
    Box(
        modifier = Modifier
            .size(72.dp)
            .border(4.dp, if (enabled) Color.White else Color.Gray, CircleShape)
            .padding(8.dp)
            .background(if (enabled) Color.White else Color.Gray, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    )
}
