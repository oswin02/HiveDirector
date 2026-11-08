package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.EntryPointAccessors

/** The camera of the app (QR-20). */
@Composable
internal fun rememberBarcodeCamera(): BarcodeCamera {
    val context = LocalContext.current
    return remember { EntryPointAccessors.fromApplication(context.applicationContext, ScannerEntryPoint::class.java).camera() }
}

/**
 * The camera preview of every camera view, with the torch symbol in its top corner (QR-54). The torch is off whenever
 * the view opens; a phone without a torch shows no symbol.
 */
@Composable
internal fun ScanCamera(onCode: (String) -> Unit, modifier: Modifier = Modifier, camera: BarcodeCamera = rememberBarcodeCamera()) {
    var torchOn by remember { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
        camera.Preview(onCode = onCode, torchOn = torchOn, onTorchAvailable = { torchAvailable = it }, modifier = Modifier.fillMaxSize())
        if (torchAvailable) {
            IconToggleButton(
                checked = torchOn,
                onCheckedChange = { torchOn = it },
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
            ) {
                Icon(
                    painterResource(if (torchOn) R.drawable.ic_flashlight_on else R.drawable.ic_flashlight_off),
                    contentDescription = stringResource(R.string.scanner_torch),
                    tint = Color.White,
                )
            }
        }
    }
}
